package com.pocketapk.studio.core.common

/**
 * Structured, typed application errors.
 *
 * Every system operation MUST map its failure to one of these — generic
 * Throwable messages are NOT acceptable to surface to the user.
 *
 * `userMessage` is what we render in the UI; `technicalDetail` is preserved
 * in the internal log for debugging (and shown in the Build Console's
 * "View Details" panel).
 */
sealed class AppError(
    val code: String,
    val userMessage: String,
    val technicalDetail: String? = null,
    cause: Throwable? = null
) : Throwable(userMessage, cause) {

    object SdkMissing :
        AppError("SDK_MISSING", "Android SDK was not detected on this device.")

    object JdkMissing :
        AppError("JDK_MISSING", "JDK was not detected on this device.")

    object GradleMissing :
        AppError("GRADLE_MISSING", "Gradle was not detected on this device.")

    object BuildToolsMissing :
        AppError("BUILD_TOOLS_MISSING", "Android Build Tools were not detected.")

    object PlatformMissing :
        AppError("PLATFORM_MISSING", "Required Android platform was not detected.")

    data class StorageLow(val availableBytes: Long, val requiredBytes: Long) :
        AppError(
            "STORAGE_LOW",
            "Insufficient storage to build. Required: ${requiredBytes / (1024 * 1024)} MB, " +
                "available: ${availableBytes / (1024 * 1024)} MB."
        )

    data class PermissionDenied(val permission: String) :
        AppError("PERMISSION_DENIED", "Required permission was denied: $permission")

    data class FileUnavailable(val path: String) :
        AppError("FILE_UNAVAILABLE", "Required file is unavailable: $path")

    data class InvalidProject(val reasons: List<String>) :
        AppError(
            "INVALID_PROJECT",
            "Project is not valid: ${reasons.joinToString("; ")}",
            technicalDetail = reasons.joinToString("\n")
        )

    data class ApkMissing(val expectedPath: String) :
        AppError(
            "APK_MISSING",
            "APK file was not found after the build.",
            technicalDetail = "Expected at: $expectedPath"
        )

    data class InstallBlocked(val reason: String?) :
        AppError("INSTALL_BLOCKED", "APK installation was blocked by the system.", reason)

    data class InstallFailed(val reason: String?) :
        AppError("INSTALL_FAILED", "APK installation failed.", reason)

    data class BuildProcessTerminated(val exitCode: Int) :
        AppError(
            "BUILD_PROCESS_TERMINATED",
            "The build process exited with code $exitCode.",
            exitCode.toString()
        )

    data class BuildTimeout(val timeoutMs: Long) :
        AppError("BUILD_TIMEOUT", "The build did not complete within the timeout.")

    data class OutOfMemory(val detail: String? = null) :
        AppError("OUT_OF_MEMORY", "The device ran out of memory during the build.", detail)

    data class ProjectCorrupted(val path: String) :
        AppError("PROJECT_CORRUPTED", "Project metadata is corrupted: $path")

    data class InvalidGradleProject(val path: String) :
        AppError("INVALID_GRADLE_PROJECT", "Directory is not a Gradle project: $path")

    data class Generic(val original: Throwable) :
        AppError(
            "GENERIC",
            original.message ?: "An unexpected error occurred.",
            original.stackTraceToString()
        )

    companion object {
        fun fromThrowable(t: Throwable): AppError = when (t) {
            is AppError -> t
            is kotlin.coroutines.cancellation.CancellationException ->
                Generic(IllegalStateException("Operation cancelled"))
            is SecurityException -> PermissionDenied(t.message ?: "unknown")
            is java.io.FileNotFoundException -> FileUnavailable(t.message ?: "(unknown path)")
            is OutOfMemoryError -> OutOfMemory(t.message)
            else -> Generic(t)
        }
    }
}
