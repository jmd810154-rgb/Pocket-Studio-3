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
import com.pocketapk.studio.core.filesystem.ProjectRepository
import com.pocketapk.studio.core.model.ProjectFile
import com.pocketapk.studio.core.model.ProjectSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class CodeEditorUiState(
    val filePath: String? = null,
    val language: Language = Language.KOTLIN,
    val text: String = "",
    val originalText: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isDirty: Boolean = false,
    val lastSavedAtMs: Long = 0,
    val error: AppError? = null,
    val settings: ProjectSettings = ProjectSettings()
)

class CodeEditorViewModel(
    private val projectRepository: ProjectRepository,
    private val projectId: String,
    initialFilePath: String
) : ViewModel() {

    private val _state = MutableStateFlow(CodeEditorUiState(filePath = initialFilePath))
    val state: StateFlow<CodeEditorUiState> = _state.asStateFlow()

    private var fileRepo: FileRepository? = null

    init {
        load(initialFilePath)
        loadSettings()
    }

    fun load(path: String) {
        _state.update { it.copy(isLoading = true, error = null, filePath = path) }
        viewModelScope.launch(Dispatchers.IO) {
            val project = projectRepository.getProject(projectId) ?: run {
                _state.update { it.copy(isLoading = false, error = AppError.InvalidProject(listOf("Project not found"))) }
                return@launch
            }
            val rootDir = File(projectRepository.projectRootPath(project))
            val repo = LocalFileRepository(rootDir)
            fileRepo = repo

            // Derive language from file extension.
            val name = path.substringAfterLast('/')
            val ext = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()
            val lang = Language.fromExtension(ext)

            val result = repo.readText(path)
            when (result) {
                is AppResult.Success -> _state.update {
                    it.copy(
                        text = result.value,
                        originalText = result.value,
                        isLoading = false,
                        isDirty = false,
                        language = lang,
                        lastSavedAtMs = System.currentTimeMillis()
                    )
                }
                is AppResult.Failure -> _state.update {
                    it.copy(isLoading = false, error = result.error)
                }
                is AppResult.Cancelled -> Unit
            }
        }
    }

    private fun loadSettings() = viewModelScope.launch(Dispatchers.IO) {
        val s = projectRepository.loadSettings(projectId)
        _state.update { it.copy(settings = s) }
    }

    fun onTextChange(newText: String) {
        _state.update {
            it.copy(
                text = newText,
                isDirty = newText != it.originalText
            )
        }
        if (state.value.settings.autoSave) scheduleAutoSave()
    }

    private var autoSaveJob: kotlinx.coroutines.Job? = null
    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(800) // debounce
            saveNow()
        }
    }

    fun saveNow() {
        val path = state.value.filePath ?: return
        val text = state.value.text
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val result = fileRepo?.writeText(path, text) ?: AppResult.Failure(
                AppError.FileUnavailable(path)
            )
            when (result) {
                is AppResult.Success -> _state.update {
                    it.copy(
                        isSaving = false,
                        originalText = text,
                        isDirty = false,
                        lastSavedAtMs = System.currentTimeMillis()
                    )
                }
                is AppResult.Failure -> _state.update { it.copy(isSaving = false, error = result.error) }
                is AppResult.Cancelled -> Unit
            }
        }
    }

    fun insertText(snippet: String) {
        // Insert at end — used by the coding toolbar for symbols like { } ( ).
        val current = state.value.text
        onTextChange(current + snippet)
    }

    companion object {
        fun factory(projectRepository: ProjectRepository, projectId: String, filePath: String) =
            viewModelFactory {
                initializer { CodeEditorViewModel(projectRepository, projectId, filePath) }
            }
    }
}
