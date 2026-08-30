package com.pocketapk.studio.feature.logcat

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.pocketapk.studio.core.common.AppConstants
import com.pocketapk.studio.core.common.AppLogger
import com.pocketapk.studio.core.common.DispatcherProvider
import com.pocketapk.studio.core.model.LogEntry
import com.pocketapk.studio.core.terminal.TerminalEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Reads Android Logcat at runtime and surfaces entries to the UI.
 *
 * Implementation notes:
 *   - We use `logcat -v threadtime` via ProcessBuilder (the only way
 *     to read logcat from an app process without READ_LOGS permission,
 *     which Android blocks for normal apps).
 *   - We cap the buffer at [AppConstants.LOGCAT_MAX_ENTRIES] to bound
 *     memory on long-running sessions.
 *   - We filter by the project's package name when known, so the user
 *     is not flooded with unrelated system logs.
 */
class LogcatManager(
    private val logger: AppLogger,
    private val dispatcherProvider: DispatcherProvider
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcherProvider.io)
    private var job: Job? = null

    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    fun start(filterPackage: String? = null) {
        if (job?.isActive == true) return
        _isRunning.value = true
        job = scope.launch {
            try {
                val cmd = mutableListOf("logcat", "-v", "threadtime")
                if (filterPackage != null) {
                    // --pid filtering requires resolving the pid first; for V1 we
                    // do post-filter on the tag column instead (cheaper, simpler).
                }
                val pb = ProcessBuilder(cmd).redirectErrorStream(true)
                val proc = pb.start()
                val reader = BufferedReader(InputStreamReader(proc.inputStream))
                var line = reader.readLine()
                while (line != null) {
                    val entry = parseLogcatLine(line, filterPackage)
                    if (entry != null) {
                        _entries.update { current ->
                            (current + entry).takeLast(AppConstants.LOGCAT_MAX_ENTRIES)
                        }
                    }
                    line = reader.readLine()
                }
            } catch (e: Exception) {
                logger.e(
                    TerminalEvent.Source.LOGCAT_MANAGER,
                    "LogcatManager",
                    "Logcat read failed: ${e.message}",
                    e
                )
            } finally {
                _isRunning.value = false
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        _isRunning.value = false
    }

    fun clear() { _entries.value = emptyList() }

    /**
     * Parses a single `logcat -v threadtime` line. Sample:
     *   `12-31 23:59:59.123  1234  5678 I ActivityManager: App started`
     */
    private fun parseLogcatLine(line: String, filterPackage: String?): LogEntry? {
        val parts = line.split(" ", limit = 7)
        if (parts.size < 7) return null
        val date = parts[0]
        val time = parts[1]
        val pid = parts[2].toIntOrNull() ?: return null
        val tid = parts[3].toIntOrNull() ?: return null
        val levelCode = parts[4]
        val tag = parts[5].trimEnd(':')
        val message = parts[6]

        val level = LogEntry.Level.fromShortCode(levelCode) ?: return null

        // Filter: only show lines whose tag or message mentions the package.
        if (filterPackage != null &&
            !tag.contains(filterPackage.substringAfterLast('.'), ignoreCase = true) &&
            !message.contains(filterPackage, ignoreCase = true)) {
            return null
        }

        val ts = parseLogcatTimestamp(date, time) ?: System.currentTimeMillis()
        return LogEntry(
            timestampMs = ts,
            level = level,
            tag = tag,
            message = message,
            processId = pid,
            packageName = filterPackage
        )
    }

    private fun parseLogcatTimestamp(date: String, time: String): Long? {
        // date is "MM-DD"; use current year.
        val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val combined = "$year-$date $time"
        return runCatching {
            java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").parse(combined)?.time
        }.getOrNull()
    }
}
