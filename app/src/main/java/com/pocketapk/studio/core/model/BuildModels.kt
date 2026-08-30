package com.pocketapk.studio.core.model

import kotlinx.serialization.Serializable

/**
 * State of a single build operation. Drives the Build screen UI.
 */
@Serializable
sealed class BuildStatus {
    @Serializable
    data object Idle : BuildStatus()

    @Serializable
    data class Preparing(val message: String) : BuildStatus()

    @Serializable
    data class Running(val phase: BuildPhase) : BuildStatus()

    @Serializable
    data class Successful(
        val apkRelativePath: String,
        val apkSizeBytes: Long,
        val durationMs: Long
    ) : BuildStatus()

    @Serializable
    data class Failed(val errors: List<BuildError>) : BuildStatus()

    @Serializable
    data object Cancelled : BuildStatus()
}

/**
 * High-level phase of the build, surfaced as a label in the build console.
 */
@Serializable
enum class BuildPhase(val displayMessage: String) {
    VALIDATING("Validating project…"),
    PREPARING_ENVIRONMENT("Preparing build environment…"),
    RUNNING_GRADLE("Running Gradle…"),
    COMPILING("Compiling sources…"),
    PROCESSING_RESOURCES("Processing resources…"),
    PACKAGING("Packaging APK…"),
    SIGNING("Signing Debug APK…"),
    FINISHED("Finished")
}

/**
 * A single compile / build error parsed from Gradle output.
 */
@Serializable
data class BuildError(
    val file: String? = null,
    val line: Int? = null,
    val column: Int? = null,
    val severity: Severity = Severity.ERROR,
    val message: String
) {
    @Serializable
    enum class Severity { ERROR, WARNING, INFO }

    /** "MainActivity.kt:18" — used by the Problems panel + Logcat click-to-jump. */
    val locationLabel: String?
        get() = if (file != null) {
            if (line != null) "$file:$line" else file
        } else null
}

/**
 * A line emitted by the build console (stdout / stderr / progress).
 */
@Serializable
data class BuildConsoleLine(
    val text: String,
    val kind: Kind,
    val timestampMs: Long
) {
    @Serializable
    enum class Kind { STDOUT, STDERR, PROGRESS, INFO, SUCCESS, FAILURE }

    val isErrorLike: Boolean
        get() = kind == Kind.STDERR || kind == Kind.FAILURE
}

/**
 * Result of an APK install attempt.
 */
@Serializable
sealed class InstallResult {
    @Serializable
    data object Success : InstallResult()

    @Serializable
    data class Blocked(val reason: String?) : InstallResult()

    @Serializable
    data class Failed(val reason: String?) : InstallResult()

    @Serializable
    data object Cancelled : InstallResult()
}

/**
 * Result of running the built app on the device.
 */
@Serializable
sealed class RunResult {
    @Serializable
    data class Launched(val packageName: String) : RunResult()

    @Serializable
    data class LaunchFailed(val reason: String) : RunResult()
}

/**
 * A single Logcat entry captured at runtime.
 */
@Serializable
data class LogEntry(
    val timestampMs: Long,
    val level: Level,
    val tag: String,
    val message: String,
    val processId: Int? = null,
    val packageName: String? = null
) {
    @Serializable
    enum class Level(val shortCode: String) {
        VERBOSE("V"), DEBUG("D"), INFO("I"), WARN("W"), ERROR("E"), FATAL("F");

        companion object {
            fun fromShortCode(code: String): Level? =
                values().firstOrNull { it.shortCode.equals(code, ignoreCase = true) }
        }
    }

    /** If the message contains a recognisable source location like
     *  "MainActivity.kt:45", extracts it for click-to-jump in the UI. */
    val sourceLocation: SourceLocation?
        get() = SOURCE_LOCATION_REGEX.find(message)?.let { m ->
            SourceLocation(
                file = m.groupValues[1],
                line = m.groupValues[2].toIntOrNull()
            )
        }

    companion object {
        private val SOURCE_LOCATION_REGEX =
            Regex("""([\w./-]+\.(?:kt|java|xml)):(\d+)""")
    }
}

@Serializable
data class SourceLocation(val file: String, val line: Int?)
