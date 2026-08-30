package com.pocketapk.studio.core.common

/**
 * App-wide constants. Centralised so we never hard-code magic paths or
 * strings scattered through feature modules.
 */
object AppConstants {
    /** App-private root for user projects. */
    const val PROJECTS_DIR = "projects"

    /** App-private root for built APK outputs. */
    const val APK_OUTPUTS_DIR = "apk_outputs"

    /** Build cache (Gradle .gradle, build/). */
    const val BUILD_CACHE_DIR = "build_cache"

    /** Output path of the Debug APK produced by AGP, relative to project root. */
    const val DEBUG_APK_RELATIVE_PATH =
        "app/build/outputs/apk/debug/app-debug.apk"

    /** Maximum number of Logcat entries kept in memory. Older entries are
     *  dropped to bound memory usage on low-RAM devices. */
    const val LOGCAT_MAX_ENTRIES = 5000

    /** Maximum number of build-console lines kept in memory. */
    const val BUILD_LOG_MAX_LINES = 5000

    /** Notification channel id for the build foreground service. */
    const val BUILD_SERVICE_CHANNEL_ID = "pocketapk_build_service"

    /** Notification id used for the build foreground service. */
    const val BUILD_SERVICE_NOTIFICATION_ID = 0x5041

    /** MIME types we consider "source code". */
    val EDITABLE_EXTENSIONS = setOf(
        "kt", "java", "xml", "kts", "gradle", "json", "properties", "txt", "md", "toml"
    )

    /** Default AGP / Gradle / Kotlin / JDK version combination known to
     *  be compatible with each other on the supported Android targets.
     *  These are NOT magic strings — they are the documented compatible
     *  matrix from developer.android.com and kotlinlang.org. */
    object Versions {
        const val AGP = "8.7.3"
        const val GRADLE = "8.9"
        const val KOTLIN = "2.0.21"
        const val JDK = "17"
        const val COMPILE_SDK = 34
        const val MIN_SDK = 26
        const val TARGET_SDK = 34
    }
}
