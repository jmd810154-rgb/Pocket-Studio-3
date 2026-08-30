package com.pocketapk.studio.core.terminal

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * A very small in-memory "terminal" used to surface structured internal log
 * lines from the various managers (ProjectManager, BuildManager,
 * ProcessManager, InstallManager, LogcatManager).
 *
 * Real production logging should go to android.util.Log; this is the
 * user-visible debug channel surfaced in a future Diagnostics screen.
 */
class TerminalBus {
    private val _events = MutableSharedFlow<TerminalEvent>(
        replay = 256,
        extraBufferCapacity = 256
    )
    val events: SharedFlow<TerminalEvent> = _events.asSharedFlow()

    suspend fun emit(event: TerminalEvent) { _events.emit(event) }
    fun tryEmit(event: TerminalEvent) { _events.tryEmit(event) }
}

data class TerminalEvent(
    val source: Source,
    val level: Level,
    val tag: String,
    val message: String,
    val timestampMs: Long = System.currentTimeMillis()
) {
    enum class Level { DEBUG, INFO, WARN, ERROR }
    enum class Source { PROJECT_MANAGER, BUILD_MANAGER, PROCESS_MANAGER,
        INSTALL_MANAGER, LOGCAT_MANAGER, GENERIC }
}
