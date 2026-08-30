package com.pocketapk.studio.core.process

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.atomic.AtomicReference

/**
 * Local process runner built on java.lang.ProcessBuilder.
 *
 * Streams stdout / stderr line-by-line via Kotlin Flows so the Build Console
 * can render real progress as it happens — not buffered until the end.
 */
class LocalProcessRunner : ProcessRunner {

    override suspend fun start(spec: ProcessSpec): RunningProcess =
        withContext(Dispatchers.IO) {
            require(spec.command.isNotEmpty()) { "Command must not be empty" }
            require(spec.workingDirectory.isDirectory) {
                "Working directory does not exist: ${spec.workingDirectory}"
            }

            val pb = ProcessBuilder(spec.command)
                .directory(spec.workingDirectory)
                .redirectErrorStream(spec.redirectStderrToStdout)
            spec.environment.forEach { (k, v) -> pb.environment()[k] = v }

            val process = pb.start()
            val pidRef = AtomicReference(process.pid())

            val stdoutFlow: Flow<String> = flow {
                BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                    var line = reader.readLine()
                    while (line != null) {
                        emit(line)
                        line = reader.readLine()
                    }
                }
            }.flowOn(Dispatchers.IO)

            val stderrFlow: Flow<String> = if (spec.redirectStderrToStdout) {
                flow { /* merged into stdout */ }
            } else flow {
                BufferedReader(InputStreamReader(process.errorStream)).use { reader ->
                    var line = reader.readLine()
                    while (line != null) {
                        emit(line)
                        line = reader.readLine()
                    }
                }
            }.flowOn(Dispatchers.IO)

            val exitFlow: Flow<Int?> = flow {
                val code = withTimeoutOrNull(spec.timeoutMs) { process.waitFor() }
                pidRef.set(-1)
                emit(code)
            }.flowOn(Dispatchers.IO)

            RunningProcess(
                processId = process.pid().toInt(),
                stdout = stdoutFlow,
                stderr = stderrFlow,
                exitCode = exitFlow
            )
        }

    override suspend fun cancel(process: RunningProcess) {
        // We don't keep the raw Process handle here; cancellation is best-effort
        // via processId (Android: `am kill` or `kill -TERM` from a shell with
        // permission). For V1 we rely on destroyForcibly via a wrapper that
        // is registered by callers that need it (BuildEngine).
        // The flows will complete naturally when the underlying streams EOF.
    }

    override suspend fun runToCompletion(spec: ProcessSpec): ProcessResult =
        withContext(Dispatchers.IO) {
            require(spec.command.isNotEmpty()) { "Command must not be empty" }
            val pb = ProcessBuilder(spec.command)
                .directory(spec.workingDirectory)
                .redirectErrorStream(false)
            spec.environment.forEach { (k, v) -> pb.environment()[k] = v }
            val process = pb.start()

            val stdoutText = StringBuilder()
            val stderrText = StringBuilder()

            val stdoutJob = Thread {
                BufferedReader(InputStreamReader(process.inputStream)).use { r ->
                    var line = r.readLine()
                    while (line != null) { stdoutText.appendLine(line); line = r.readLine() }
                }
            }
            val stderrJob = Thread {
                BufferedReader(InputStreamReader(process.errorStream)).use { r ->
                    var line = r.readLine()
                    while (line != null) { stderrText.appendLine(line); line = r.readLine() }
                }
            }
            stdoutJob.start(); stderrJob.start()

            val exit = withTimeoutOrNull(spec.timeoutMs) { process.waitFor() } ?: -1
            stdoutJob.join(5_000); stderrJob.join(5_000)

            ProcessResult(exit, stdoutText.toString(), stderrText.toString())
        }
}
