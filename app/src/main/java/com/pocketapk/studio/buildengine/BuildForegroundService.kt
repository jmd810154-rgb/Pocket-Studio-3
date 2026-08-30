package com.pocketapk.studio.buildengine

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.pocketapk.studio.PocketApkStudioApp
import com.pocketapk.studio.R
import com.pocketapk.studio.core.common.AppConstants
import com.pocketapk.studio.core.terminal.TerminalEvent
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps an active Gradle build alive.
 *
 * Why: an unrooted Android device aggressively kills background processes
 * under memory pressure. A Gradle build can take a minute+; we MUST keep
 * the app in the foreground-user's awareness via a sticky notification so
 * the OS does not reap us mid-build.
 *
 * This service does NOT do the build itself — it just observes the build
 * status and surfaces it as a foreground notification. The actual build
 * is run by [LocalGradleBuildEngine] on Dispatchers.IO.
 */
class BuildForegroundService : LifecycleService() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        val projectId = intent?.getStringExtra(EXTRA_PROJECT_ID) ?: return START_NOT_STICKY
        startForeground(
            AppConstants.BUILD_SERVICE_NOTIFICATION_ID,
            buildNotification("Building APK…")
        )
        val app = applicationContext as PocketApkStudioApp
        val buildEngine = app.locator.buildEngine

        lifecycleScope.launch {
            buildEngine.observeBuildStatus(projectId).collectLatest { status ->
                when (status) {
                    is com.pocketapk.studio.core.model.BuildStatus.Successful,
                    is com.pocketapk.studio.core.model.BuildStatus.Failed,
                    is com.pocketapk.studio.core.model.BuildStatus.Cancelled -> {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    else -> {
                        val msg = when (status) {
                            is com.pocketapk.studio.core.model.BuildStatus.Preparing -> status.message
                            is com.pocketapk.studio.core.model.BuildStatus.Running -> status.phase.displayMessage
                            else -> "Building…"
                        }
                        notifyUpdate(buildNotification(msg))
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(text: String): android.app.Notification {
        val channelId = AppConstants.BUILD_SERVICE_CHANNEL_ID
        val intent = Intent(this, com.pocketapk.studio.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = android.app.PendingIntent.getActivity(
            this, 0, intent,
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
        )
        return androidx.core.app.NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.build_service_title))
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(true)
            .setContentIntent(pi)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun notifyUpdate(n: android.app.Notification) {
        val nm = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.notify(AppConstants.BUILD_SERVICE_NOTIFICATION_ID, n)
    }

    companion object {
        const val EXTRA_PROJECT_ID = "project_id"
        fun start(context: Context, projectId: String) {
            val intent = Intent(context, BuildForegroundService::class.java).apply {
                putExtra(EXTRA_PROJECT_ID, projectId)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
