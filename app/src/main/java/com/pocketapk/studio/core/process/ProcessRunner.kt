package com.pocketapk.studio.core.process

import kotlinx.coroutines.flow.Flow

/**
 * A snapshot of a running process, with live stdout / stderr streaming.
 *
 * Designed so the Build Console can render real stdout/stderr as it arrives
 * (NOT after the process exits — Gradle builds can take minutes).
 */
data class RunningProcess(
    val processId: Int,
    val stdout: Flow<String>,
    val stderr: Flow<String>,
    val exitCode: Flow<Int?>
)

/**
 * Parameters for spawning a child process. All paths MUST be absolute and
 * MUST live inside app-private storage — no implicit working-directory
 * fallback, so we never accidentally execute something arbitrary.
 */
data class ProcessSpec(
    val command: List<String>,
    val workingDirectory: java.io.File,
    val environment: Map<String, String> = emptyMap(),
    val timeoutMs: Long = 30L * 60L * 1000L,
    val redirectStderrToStdout: Boolean = false
)

/**
 * Abstraction over ProcessBuilder so feature code can be unit-tested
 * with a fake runner (no real subprocesses spawned in JVM tests).
 */
interface ProcessRunner {
    /** Starts a process. The returned object exposes streaming stdout/stderr. */
    suspend fun start(spec: ProcessSpec): RunningProcess

    /** Cancels a running process. Best-effort — the OS may delay cleanup. */
    suspend fun cancel(process: RunningProcess)

    /**
     * Convenience helper: runs a process to completion and returns the merged
     * output + exit code. Use [start] when you need streaming output.
     */
    suspend fun runToCompletion(spec: ProcessSpec): ProcessResult
}

data class ProcessResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String
) {
    val isSuccess: Boolean get() = exitCode == 0
}
