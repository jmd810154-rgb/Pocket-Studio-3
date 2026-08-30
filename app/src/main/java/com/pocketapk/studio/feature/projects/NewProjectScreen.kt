package com.pocketapk.studio.feature.projects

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.core.model.ProjectTemplateKind
import com.pocketapk.studio.core.model.SourceLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewProjectScreen(
    onCancel: () -> Unit,
    onCreated: (String) -> Unit
) {
    val services = LocalServices.current
    val vm: NewProjectViewModel = viewModel(
        factory = NewProjectViewModel.factory(
            services.projectRepository,
            ProjectGenerator(services.projectRepository)
        )
    )
    val state by vm.state.collectAsStateWithLifecycle()

    if (state.createdProjectId != null) {
        onCreated(state.createdProjectId!!)
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New Project") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Cancel")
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Template selection
            SectionCard("Template") {
                ProjectTemplateKind.values().forEach { kind ->
                    FilterChip(
                        selected = state.template == kind,
                        onClick = { vm.onTemplateChange(kind) },
                        label = { Text(ProjectTemplates.byKind(kind).displayName) }
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }

            // Application name
            OutlinedTextField(
                value = state.name,
                onValueChange = vm::onNameChange,
                label = { Text("Application Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Package name
            OutlinedTextField(
                value = state.packageName,
                onValueChange = vm::onPackageChange,
                label = { Text("Package Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Language toggle (auto-driven by template, but user-overrideable)
            Text("Language", style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow {
                SourceLanguage.values().forEachIndexed { index, lang ->
                    SegmentedButton(
                        selected = state.language == lang,
                        onClick = { vm.onLanguageChange(lang) },
                        shape = SegmentedButtonDefaults.itemShape(index, SourceLanguage.values().size),
                        label = { Text(if (lang == SourceLanguage.KOTLIN) "Kotlin" else "Java") }
                    )
                }
            }

            // SDK sliders
            SectionCard("Minimum SDK: API ${state.minSdk} (Android ${minSdkToVersionName(state.minSdk)})") {
                Slider(
                    value = state.minSdk.toFloat(),
                    onValueChange = { vm.onMinSdkChange(it.toInt()) },
                    valueRange = 21f..34f,
                    steps = 12
                )
            }

            SectionCard("Target SDK: API ${state.targetSdk}") {
                Slider(
                    value = state.targetSdk.toFloat(),
                    onValueChange = { vm.onTargetSdkChange(it.toInt()) },
                    valueRange = 26f..34f,
                    steps = 8
                )
            }

            state.error?.let { err ->
                Text(
                    "Error: ${err.userMessage}",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Create / Cancel
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onCancel) { Text("Cancel") }
                Button(
                    onClick = vm::create,
                    enabled = !state.isCreating
                ) {
                    if (state.isCreating) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.height(0.dp))
                    }
                    Text(if (state.isCreating) "Creating…" else "Create Project")
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

private fun minSdkToVersionName(api: Int): String = when (api) {
    21 -> "5.0 Lollipop"
    22 -> "5.1 Lollipop"
    23 -> "6.0 Marshmallow"
    24 -> "7.0 Nougat"
    25 -> "7.1 Nougat"
    26 -> "8.0 Oreo"
    27 -> "8.1 Oreo"
    28 -> "9.0 Pie"
    29 -> "10"
    30 -> "11"
    31 -> "12"
    32 -> "12L"
    33 -> "13"
    34 -> "14"
    else -> ""
}
