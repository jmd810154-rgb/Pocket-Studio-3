package com.pocketapk.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketapk.studio.core.preferences.PreferencesRepository
import com.pocketapk.studio.ui.navigation.PocketApkStudioNavHost
import com.pocketapk.studio.ui.theme.PocketApkStudioTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            ProvideServices {
                val services = LocalServices.current
                val prefs by services.preferencesRepository.observe()
                    .collectAsStateWithLifecycle(initialValue = null)
                val darkTheme = prefs?.darkTheme ?: true

                PocketApkStudioTheme(darkTheme = darkTheme) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        PocketApkStudioNavHost()
                    }
                }
            }
        }
    }
}
