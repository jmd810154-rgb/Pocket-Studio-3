package com.pocketapk.studio.feature.apk

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.pocketapk.studio.core.common.AppConstants
import com.pocketapk.studio.core.common.AppError
import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.common.appResult
import com.pocketapk.studio.core.model.InstallResult
import java.io.File

/**
 * Installs a built APK using Android's standard package-install flow.
 *
 * Per the master prompt: we do NOT pretend installation happened. We
 * surface the system's installer intent, which will show the proper
 * confirmation dialog (and the user must approve, including granting
 * "install unknown apps" permission if Pocket APK Studio doesn't have it).
 *
 * The actual installation result is delivered asynchronously by the
 * package installer; V1 surfaces it via the next time we resume the
 * activity and check whether the target package is now installed.
 */
class ApkInstaller(private val context: Context) {

    /**
     * Launches the system installer for the given APK file.
     * Returns the intent's success or failure to *launch*, NOT the
     * installation result — that arrives later, asynchronously.
     */
    suspend fun install(apkFile: File): AppResult<InstallResult> = appResult {
        require(apkFile.exists()) { "APK file does not exist: ${apkFile.absolutePath}" }
        require(apkFile.length() > 0) { "APK file is empty: ${apkFile.absolutePath}" }
        require(apkFile.extension.lowercase() == "apk") { "Not an APK file" }

        val uri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
        } else {
            Uri.fromFile(apkFile)
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_GRANT_READ_URI_PERMISSION
        }

        // If we cannot start the activity, surface the real reason — never
        // pretend "installed = true" without the system installer actually
        // running.
        try {
            context.startActivity(intent)
        } catch (e: SecurityException) {
            throw AppError.InstallBlocked(
                "Pocket APK Studio is not allowed to install unknown apps. " +
                    "Open Android Settings → Apps → Pocket APK Studio → " +
                    "Install unknown apps → Allow."
            )
        } catch (e: Exception) {
            throw AppError.InstallFailed(e.message ?: e::class.simpleName)
        }

        // We return Blocked here because the user must approve in the system
        // UI before install completes; the actual success is observable via
        // isPackageInstalled() once the user returns to the app.
        InstallResult.Blocked(reason = "Tap Install in the system dialog to confirm.")
    }

    /** Returns true if the given package name is currently installed. */
    fun isPackageInstalled(packageName: String): Boolean = try {
        context.packageManager.getPackageInfo(packageName, 0) != null
    } catch (e: Exception) { false }

    /** Launches the installed app's main Activity, if present. */
    suspend fun launch(packageName: String): AppResult<InstallResult> = appResult {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: throw AppError.Generic(
                IllegalStateException("No launchable Activity for $packageName")
            )
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
            InstallResult.Success
        } catch (e: Exception) {
            throw AppError.InstallFailed(e.message)
        }
    }
}
