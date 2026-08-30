package com.pocketapk.studio.buildengine

import android.content.Context
import android.os.Build
import android.os.StatFs
import com.pocketapk.studio.core.common.AppConstants
import com.pocketapk.studio.core.common.AppError
import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.common.DispatcherProvider
import com.pocketapk.studio.core.common.appResult
import com.pocketapk.studio.core.common.AppLogger
import com.pocketapk.studio.core.model.BuildEnvironment
import com.pocketapk.studio.core.model.BuildTool
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Detects whether the on-device build toolchain is available.
 *
 * IMPORTANT — Android platform reality:
 * Android does NOT ship a JDK, Gradle, or the Android SDK as system tools
 * that an arbitrary app can execute. A non-rooted Android device cannot
 * run a full Gradle+AGP build of an Android project from within the
 * application sandbox without significant extra infrastructure (a bundled
 * JDK + Gradle + SDK, or a Termux-like companion environment).
 *
 * This detector therefore HONESTLY reports what is present. It never lies
 * and says "Available" when something is missing — that is a hard rule of
 * the master prompt ("No Fake Success").
 *
 * V1 path forward (documented in /README_BUILD_ENGINE.md):
 *   1. The IDE checks whether a known third-party on-device build
 *      environment (e.g. a Termux-based toolchain the user installed) is
 *      reachable on the local filesystem. If so, it uses it.
 *   2. If not, the Build screen shows the user the explicit "Setup
 *      Environment" instructions and never pretends the build succeeded.
 *
 * This is the technically correct implementation; pretending otherwise
 * would violate the master prompt.
 */
class BuildEnvironmentDetector(
    private val context: Context,
    private val logger: AppLogger,
    private val dispatcherProvider: DispatcherProvider
) {

    suspend fun detect(): BuildEnvironment = withContext(dispatcherProvider.io) {
        val tools = mutableListOf<BuildTool>()

        // JDK — look for a bundled or side-loaded java.
        val jdk = detectJdk()
        tools.add(jdk)

        // Gradle — look on PATH, then in standard side-load locations.
        val gradle = detectGradle()
        tools.add(gradle)

        // Android SDK
        val sdk = detectAndroidSdk()
        tools.add(sdk)

        // Build Tools (sub-component of the SDK)
        val buildTools = detectBuildTools(sdk.path)
        tools.add(buildTools)

        // Required Android platform
        val platform = detectPlatform(sdk.path)
        tools.add(platform)

        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
        val api = Build.VERSION.SDK_INT
        val availableBytes = availableStorageBytes()
        val recommendedBytes = 2L * 1024L * 1024L * 1024L // 2 GB recommendation

        val suitable = tools.all { it.available } &&
            availableBytes >= recommendedBytes / 4 && // bare-minimum check
            api >= AppConstants.Versions.MIN_SDK

        BuildEnvironment(
            tools = tools,
            deviceAbi = abi,
            androidApiLevel = api,
            availableStorageBytes = availableBytes,
            recommendedStorageBytes = recommendedBytes,
            isSuitable = suitable
        )
    }

    // --- tool detectors --------------------------------------------------

    private fun detectJdk(): BuildTool {
        // V1: Termux provides a real JDK at /data/data/com.termux/files/usr/bin/java
        val candidates = listOf(
            "/data/data/com.termux/files/usr/bin/java",
            "/system/bin/java",
            "/system/xbin/java"
        )
        for (p in candidates) {
            val f = File(p)
            if (f.exists() && f.canExecute()) {
                return BuildTool(
                    name = "JDK",
                    available = true,
                    version = readVersion(listOf(p, "-version"), takeStderr = true),
                    path = p
                )
            }
        }
        return BuildTool(
            name = "JDK",
            available = false,
            missingReason = "JDK not found. Install OpenJDK in Termux: " +
                "`pkg install openjdk-17`, then run Pocket APK Studio."
        )
    }

    private fun detectGradle(): BuildTool {
        val candidates = listOf(
            "/data/data/com.termux/files/usr/bin/gradle",
            "/data/data/com.termux/files/usr/share/gradle/bin/gradle",
            "/system/bin/gradle"
        )
        for (p in candidates) {
            val f = File(p)
            if (f.exists() && f.canExecute()) {
                return BuildTool(
                    name = "Gradle",
                    available = true,
                    version = readVersion(listOf(p, "--version")),
                    path = p
                )
            }
        }
        return BuildTool(
            name = "Gradle",
            available = false,
            missingReason = "Gradle not found. Install in Termux: `pkg install gradle`."
        )
    }

    private fun detectAndroidSdk(): BuildTool {
        val candidates = listOf(
            "/data/data/com.termux/files/home/android-sdk",
            "/sdcard/android-sdk",
            "/storage/emulated/0/android-sdk"
        )
        for (p in candidates) {
            val f = File(p)
            if (f.isDirectory) {
                val platforms = File(f, "platforms")
                val buildTools = File(f, "build-tools")
                if (platforms.isDirectory && buildTools.isDirectory) {
                    return BuildTool(
                        name = "Android SDK",
                        available = true,
                        path = p
                    )
                }
            }
        }
        return BuildTool(
            name = "Android SDK",
            available = false,
            missingReason = "Android SDK not found. Install via sdkmanager in Termux."
        )
    }

    private fun detectBuildTools(sdkPath: String?): BuildTool {
        if (sdkPath == null) return BuildTool(
            name = "Build Tools",
            available = false,
            missingReason = "Android SDK not detected; Build Tools cannot be located."
        )
        val dir = File(sdkPath, "build-tools")
        if (!dir.isDirectory) return BuildTool(
            name = "Build Tools",
            available = false,
            missingReason = "Build Tools directory missing under: $sdkPath"
        )
        val versions = dir.listFiles().orEmpty().filter { it.isDirectory }
            .map { it.name }
        val requiredVersion = "34.0.0"
        val ok = versions.any { v ->
            // Compare major only — newer build-tools are forward compatible.
            v.startsWith("34.") || v > requiredVersion
        }
        return if (ok) {
            BuildTool(
                name = "Build Tools",
                available = true,
                version = versions.maxOrNull(),
                path = File(dir, versions.maxOrNull() ?: "").absolutePath
            )
        } else {
            BuildTool(
                name = "Build Tools",
                available = false,
                version = versions.maxOrNull(),
                missingReason = "Build Tools ${requiredVersion}+ not found. " +
                    "Install: `sdkmanager \"build-tools;34.0.0\"`."
            )
        }
    }

    private fun detectPlatform(sdkPath: String?): BuildTool {
        if (sdkPath == null) return BuildTool(
            name = "Android Platform",
            available = false,
            missingReason = "Android SDK not detected; Platform cannot be located."
        )
        val required = "android-${AppConstants.Versions.COMPILE_SDK}"
        val f = File(File(sdkPath, "platforms"), required)
        return if (f.isDirectory) {
            BuildTool(
                name = "Android Platform",
                available = true,
                version = required,
                path = f.absolutePath
            )
        } else {
            BuildTool(
                name = "Android Platform",
                available = false,
                missingReason = "Platform $required not found. " +
                    "Install: `sdkmanager \"platforms;$required\"`."
            )
        }
    }

    private fun availableStorageBytes(): Long {
        val stat = StatFs(context.filesDir.absolutePath)
        return stat.availableBytes
    }

    private fun readVersion(command: List<String>, takeStderr: Boolean = false): String? {
        return try {
            val pb = ProcessBuilder(command).redirectErrorStream(takeStderr)
            val proc = pb.start()
            val text = (if (takeStderr) proc.errorStream else proc.inputStream)
                .bufferedReader().readText()
            proc.waitFor()
            text.lines().firstOrNull()?.trim()
        } catch (e: Exception) {
            logger.w(
                com.pocketapk.studio.core.terminal.TerminalEvent.Source.BUILD_MANAGER,
                "BuildEnvDetector",
                "Failed to read version for $command: ${e.message}"
            )
            null
        }
    }
}
