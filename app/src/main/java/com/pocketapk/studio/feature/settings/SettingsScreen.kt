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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.core.preferences.AppPreferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val services = LocalServices.current
    val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(services.preferencesRepository))
    val prefs by vm.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val p = prefs ?: return@Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionCard("Editor") {
                SettingRow("Font size (${p.editorFontSizeSp} sp)") {
                    Slider(
                        value = p.editorFontSizeSp.toFloat(),
                        onValueChange = { vm.setFontSize(it.toInt()) },
                        valueRange = 8f..32f
                    )
                }
                SettingRow("Tab width (${p.tabWidthSpaces} sp)") {
                    Slider(
                        value = p.tabWidthSpaces.toFloat(),
                        onValueChange = { vm.setTabWidth(it.toInt()) },
                        valueRange = 2f..8f,
                        steps = 5
                    )
                }
                ToggleRow("Show line numbers", p.showLineNumbers, vm::setShowLineNumbers)
                ToggleRow("Word wrap", p.wordWrap, vm::setWordWrap)
                ToggleRow("Auto save", p.autoSave, vm::setAutoSave)
                ToggleRow("Syntax highlighting", p.syntaxHighlightingEnabled, vm::setSyntaxHighlighting)
            }

            SectionCard("Build") {
                Text("Build verbosity", style = MaterialTheme.typography.bodyMedium)
                SingleChoiceSegmentedButtonRow {
                    AppPreferences.BuildVerbosity.values().forEachIndexed { index, v ->
                        SegmentedButton(
                            selected = p.buildVerbosity == v,
                            onClick = { vm.setBuildVerbosity(v) },
                            shape = SegmentedButtonDefaults.itemShape(index, AppPreferences.BuildVerbosity.values().size),
                            label = { Text(v.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }

            SectionCard("Appearance") {
                ToggleRow("Dark theme", p.darkTheme, vm::setDarkTheme)
            }

            SectionCard("System") {
                Text(
                    "Projects root: ${services.projectsDir.absolutePath}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Build cache: ${services.buildCacheDir.absolutePath}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "APK outputs: ${services.apkOutputsDir.absolutePath}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun SettingRow(label: String, content: @Composable () -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        content()
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}
