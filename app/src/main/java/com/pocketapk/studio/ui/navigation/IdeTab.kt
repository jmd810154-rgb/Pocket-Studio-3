package com.pocketapk.studio.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Android
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Tabs available inside an open project (the IDE's bottom-nav).
 */
enum class IdeTab(val label: String, val icon: ImageVector) {
    FILES("Files", Icons.Filled.Description),
    EDITOR("Editor", Icons.Filled.Description),
    BUILD("Build", Icons.Filled.Build),
    RUN("Run", Icons.Filled.PlayArrow),
    LOGCAT("Logcat", Icons.Filled.Terminal),
    APK("APK", Icons.Filled.Android)
}
