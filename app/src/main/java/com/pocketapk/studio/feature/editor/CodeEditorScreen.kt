package com.pocketapk.studio.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.ui.theme.LocalIdeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeEditorScreen(
    projectId: String,
    initialFileRelativePath: String,
    onBack: () -> Unit
) {
    val services = LocalServices.current
    val vm: CodeEditorViewModel = viewModel(
        factory = CodeEditorViewModel.factory(
            services.projectRepository,
            projectId,
            initialFileRelativePath
        )
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val colors = LocalIdeColors.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            state.filePath?.substringAfterLast('/') ?: "Editor",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = FontFamily.Monospace
                        )
                        val saveLabel = when {
                            state.isSaving -> "Saving…"
                            state.isDirty -> "Unsaved"
                            else -> "Saved"
                        }
                        Text(
                            saveLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        // Save-before-leave: never lose user code on a back press.
                        if (state.isDirty) vm.saveNow()
                        onBack()
                    }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        enabled = state.isDirty && !state.isSaving,
                        onClick = { vm.saveNow() }
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = "Save")
                    }
                }
            )
        },
        bottomBar = { CodingToolbar(onInsert = vm::insertText) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(colors.editorBackground)
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                CodeEditor(
                    text = state.text,
                    onTextChange = vm::onTextChange,
                    language = state.language,
                    fontSizeSp = state.settings.editorFontSizeSp,
                    showLineNumbers = state.settings.showLineNumbers,
                    tabWidthSpaces = state.settings.tabWidthSpaces,
                    wordWrap = state.settings.wordWrap,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun CodingToolbar(onInsert: (String) -> Unit) {
    val symbols = listOf("{ }", "( )", "[ ]", "< >", "=", ";", ":", "/", "\"", "'", "->", "Tab")
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(symbols) { sym ->
                ToolbarButton(label = sym, onClick = {
                    val toInsert = when (sym) {
                        "Tab" -> "    " // 4 spaces — V1 default
                        "{ }" -> "{ }"
                        "( )" -> "()"
                        "[ ]" -> "[]"
                        "< >" -> "<>"
                        else -> sym
                    }
                    onInsert(toInsert)
                })
            }
        }
    }
}

@Composable
private fun ToolbarButton(label: String, onClick: () -> Unit) {
    androidx.compose.material3.TextButton(
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = 4.dp)
    ) {
        Text(
            label,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
