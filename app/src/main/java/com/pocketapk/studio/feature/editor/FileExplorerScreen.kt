package com.pocketapk.studio.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.core.model.ProjectFile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileExplorerScreen(
    projectId: String,
    onOpenFile: (String) -> Unit
) {
    val services = LocalServices.current
    val vm: FileExplorerViewModel = viewModel(
        factory = FileExplorerViewModel.factory(services.projectRepository, projectId)
    )
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(projectId) { vm.load() }

    var showCreateFileDialog by remember { mutableStateOf<CreateFileRequest?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Files") },
                actions = {
                    IconButton(onClick = { vm.refresh() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = {
                        showCreateFileDialog = CreateFileRequest(parent = "", isDir = false)
                    }) { Icon(Icons.Filled.NoteAdd, contentDescription = "New File") }
                    IconButton(onClick = {
                        showCreateFileDialog = CreateFileRequest(parent = "", isDir = true)
                    }) { Icon(Icons.Filled.CreateNewFolder, contentDescription = "New Folder") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = vm::setSearch,
                placeholder = { Text("Search files…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )

            state.error?.let { err ->
                Text(
                    text = err.userMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }

            state.root?.let { root ->
                LazyColumn {
                    items(
                        items = flattenedVisible(root, state.expandedPaths, state.searchQuery),
                        key = { it.absolutePath }
                    ) { entry ->
                        FileRow(
                            entry = entry,
                            onClick = {
                                if (entry.file.isDirectory) vm.toggleExpansion(entry.file.relativePath)
                                else if (entry.file is ProjectFile.File) onOpenFile(entry.file.relativePath)
                            },
                            onCreateIn = { dir -> showCreateFileDialog = CreateFileRequest(dir, isDir = false) },
                            onDelete = { vm.delete(entry.file.relativePath) }
                        )
                    }
                }
            }
        }
    }

    showCreateFileDialog?.let { req ->
        CreateFileDialog(
            isDirectory = req.isDirectory,
            parentDir = req.parent.ifEmpty { "(root)" },
            onDismiss = { showCreateFileDialog = null },
            onConfirm = { name ->
                val target = if (req.parent.isEmpty()) name else "${req.parent}/$name"
                if (req.isDirectory) vm.createDirectory(req.parent, name) else vm.createFile(req.parent, name)
                showCreateFileDialog = null
            }
        )
    }
}

@Composable
private fun FileRow(
    entry: FileEntry,
    onClick: () -> Unit,
    onCreateIn: (String) -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val file = entry.file
    val icon = if (file.isDirectory) Icons.Filled.Folder else Icons.Filled.Description

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(start = (8 + entry.depth * 16).dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                file.name,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace
            )
            if (file is ProjectFile.File) {
                Text(
                    file.typeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                if (file.isDirectory) {
                    DropdownMenuItem(
                        text = { Text("New file here") },
                        onClick = {
                            menuOpen = false
                            onCreateIn(file.relativePath)
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Delete") },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
private fun CreateFileDialog(
    isDirectory: Boolean,
    parentDir: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isDirectory) "New Folder" else "New File") },
        text = {
            Column {
                Text("Parent: $parentDir", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isDirectory) "Folder name" else "File name (e.g. MainActivity.kt)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onConfirm(name) }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private data class CreateFileRequest(val parent: String, val isDirectory: Boolean)

internal data class FileEntry(val file: ProjectFile, val depth: Int)

/**
 * Flattens the recursive tree into the visible (expanded) list, optionally
 * filtered by the search query.
 */
internal fun flattenedVisible(
    root: ProjectFile.Dir,
    expandedPaths: Set<String>,
    search: String
): List<FileEntry> {
    val out = mutableListOf<FileEntry>()
    fun walk(dir: ProjectFile.Dir, depth: Int) {
        // children already sorted dir-first-then-name by the repository
        dir.children.forEach { child ->
            val matchesSearch = search.isBlank() ||
                child.name.contains(search, ignoreCase = true) ||
                (child is ProjectFile.Dir && containsMatch(child, search))
            if (matchesSearch) {
                out.add(FileEntry(child, depth))
                if (child is ProjectFile.Dir && (expandedPaths.contains(child.relativePath) || search.isNotBlank())) {
                    walk(child, depth + 1)
                }
            }
        }
    }
    walk(root, 0)
    return out
}

private fun containsMatch(dir: ProjectFile.Dir, search: String): Boolean {
    return dir.children.any {
        it.name.contains(search, ignoreCase = true) ||
            (it is ProjectFile.Dir && containsMatch(it, search))
    }
}
