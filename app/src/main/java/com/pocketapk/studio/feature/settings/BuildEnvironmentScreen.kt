package com.pocketapk.studio.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.core.model.BuildEnvironment
import kotlinx.coroutines.flow.MutableStateFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildEnvironmentScreen(onBack: () -> Unit) {
    val services = LocalServices.current
    var env by remember { mutableStateOf<BuildEnvironment?>(null) }

    LaunchedEffect(Unit) {
        env = services.environmentDetector.detect()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Build Environment") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val e = env
            if (e == null) {
                Text("Checking environment…", style = MaterialTheme.typography.bodyMedium)
            } else {
                HeaderCard(e)
                Spacer(Modifier.height(8.dp))
                e.tools.forEach { tool ->
                    ToolRow(tool.name, tool.available, tool.version, tool.missingReason)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "How to set up the build environment",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    setupInstructions(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HeaderCard(env: BuildEnvironment) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (env.isReady) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                if (env.isReady) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = null
            )
            Column {
                Text(
                    if (env.isReady) "Environment ready" else "Environment not ready",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Device ABI: ${env.deviceAbi}  •  Android API ${env.androidApiLevel}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Free storage: ${env.availableStorageBytes / (1024 * 1024)} MB " +
                        "(recommended ${env.recommendedStorageBytes / (1024 * 1024)} MB)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun ToolRow(name: String, available: Boolean, version: String?, missingReason: String?) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    if (available) "✓ Available" else "✗ Missing",
                    color = if (available) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            version?.let { Text("Version: $it", style = MaterialTheme.typography.bodySmall) }
            missingReason?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun setupInstructions(): String = """
On a non-rooted Android phone, Pocket APK Studio needs a side-loaded build
toolchain to actually compile Gradle projects. The most reliable way is to
install Termux (F-Droid build recommended) and run:

    pkg install openjdk-17 gradle
    sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"

Once installed, Pocket APK Studio's BuildEnvironmentDetector will find these
tools automatically and the Build tab will run real Gradle builds.

Without this setup, the Build tab will report the missing components
honestly — it never pretends the build succeeded.
""".trimIndent()
