package com.pocketapk.studio

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * Convenience accessor for the [ServiceLocator] inside any composable.
 *
 * Usage:
 *   val services = LocalServices.current
 *   val buildEngine = services.buildEngine
 */
val LocalServices = staticCompositionLocalOf<ServiceLocator> {
    error("ServiceLocator not provided. Wrap your UI in ProvideServices().")
}

@Composable
fun ProvideServices(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext as Application
    val app = context as PocketApkStudioApp
    val locator = remember { app.locator }
    CompositionLocalProvider(LocalServices provides locator, content = content)
}
