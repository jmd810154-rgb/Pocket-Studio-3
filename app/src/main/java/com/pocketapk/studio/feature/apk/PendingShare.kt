package com.pocketapk.studio.feature.apk

/**
 * Tiny static holder used to pass the APK file path that the user wants to
 * share / export back to the host Activity (which has the proper
 * startActivity call to launch the chooser). Kept minimal and obviously
 * marked as the V1 sharing bridge — a future refactor will move this to
 * the activity-result-API style.
 */
object PendingShare {
    @Volatile var requestedShareApkPath: String? = null
}
