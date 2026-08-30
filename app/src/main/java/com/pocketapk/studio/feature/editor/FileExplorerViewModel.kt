package com.pocketapk.studio.feature.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.core.common.AppError
import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.filesystem.FileRepository
import com.pocketapk.studio.core.filesystem.LocalFileRepository
import com.pocketapk.studio.core.filesystem.LocalProjectRepository
import com.pocketapk.studio.core.filesystem.ProjectRepository
import com.pocketapk.studio.core.model.ProjectFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class FileExplorerUiState(
    val root: ProjectFile.Dir? = null,
    val expandedPaths: Set<String> = setOf(),
    val isLoading: Boolean = false,
    val error: AppError? = null,
    val searchQuery: String = ""
)

class FileExplorerViewModel(
    private val projectRepository: ProjectRepository,
    private val projectId: String
) : ViewModel() {

    private val _state = MutableStateFlow(FileExplorerUiState())
    val state: StateFlow<FileExplorerUiState> = _state.asStateFlow()

    private var fileRepo: FileRepository? = null

    fun load() {
        viewModelScope.launch(Dispatchers.IO) {
            val project = projectRepository.getProject(projectId) ?: run {
                _state.update { it.copy(error = AppError.InvalidProject(listOf("Project not found: $projectId"))) }
                return@launch
            }
            val rootDir = File(projectRepository.projectRootPath(project))
            val repo = LocalFileRepository(rootDir)
            fileRepo = repo
            val tree = repo.listTree()
            when (tree) {
                is AppResult.Success -> _state.update {
                    it.copy(root = tree.value, isLoading = false)
                }
                is AppResult.Failure -> _state.update { it.copy(error = tree.error, isLoading = false) }
                is AppResult.Cancelled -> Unit
            }
        }
    }

    fun toggleExpansion(relativePath: String) {
        _state.update { current ->
            val next = if (current.expandedPaths.contains(relativePath)) {
                current.expandedPaths - relativePath
            } else current.expandedPaths + relativePath
            current.copy(expandedPaths = next)
        }
    }

    fun setSearch(query: String) = _state.update { it.copy(searchQuery = query) }

    fun refresh() = load()

    fun createFile(parentDir: String, name: String) = viewModelScope.launch(Dispatchers.IO) {
        fileRepo?.writeText("$parentDir/$name".trim('/'), "")?.also { load() }
    }

    fun createDirectory(parentDir: String, name: String) = viewModelScope.launch(Dispatchers.IO) {
        fileRepo?.createDirectory("$parentDir/$name".trim('/'))?.also { load() }
    }

    fun delete(relativePath: String) = viewModelScope.launch(Dispatchers.IO) {
        fileRepo?.delete(relativePath)?.also { load() }
    }

    fun rename(fromRelative: String, toRelative: String) = viewModelScope.launch(Dispatchers.IO) {
        fileRepo?.rename(fromRelative, toRelative)?.also { load() }
    }

    fun copy(fromRelative: String, toRelative: String) = viewModelScope.launch(Dispatchers.IO) {
        fileRepo?.copy(fromRelative, toRelative)?.also { load() }
    }

    companion object {
        fun factory(projectRepository: ProjectRepository, projectId: String) = viewModelFactory {
            initializer { FileExplorerViewModel(projectRepository, projectId) }
        }
    }
}
