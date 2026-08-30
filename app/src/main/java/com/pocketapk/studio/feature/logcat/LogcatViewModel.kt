package com.pocketapk.studio.feature.logcat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.core.filesystem.ProjectRepository
import com.pocketapk.studio.core.model.LogEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LogcatUiState(
    val entries: List<LogEntry> = emptyList(),
    val isRunning: Boolean = false,
    val levelFilter: Set<LogEntry.Level> = LogEntry.Level.values().toSet(),
    val search: String = ""
)

class LogcatViewModel(
    private val logcatManager: com.pocketapk.studio.feature.logcat.LogcatManager,
    private val projectRepository: ProjectRepository,
    private val projectId: String
) : ViewModel() {

    private val _state = MutableStateFlow(LogcatUiState())
    val state: StateFlow<LogcatUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            logcatManager.entries.collect { entries ->
                _state.value = _state.value.copy(entries = entries)
            }
        }
        viewModelScope.launch {
            logcatManager.isRunning.collect { running ->
                _state.value = _state.value.copy(isRunning = running)
            }
        }
    }

    fun start() = viewModelScope.launch {
        val project = projectRepository.getProject(projectId)
        logcatManager.start(filterPackage = project?.packageName)
    }

    fun stop() = logcatManager.stop()

    fun clear() = logcatManager.clear()

    fun setSearch(s: String) { _state.value = _state.value.copy(search = s) }

    fun toggleLevel(level: LogEntry.Level) {
        val current = _state.value.levelFilter
        val next = if (current.contains(level)) current - level else current + level
        _state.value = _state.value.copy(levelFilter = next)
    }

    companion object {
        fun factory(
            logcatManager: LogcatManager,
            projectRepository: ProjectRepository,
            projectId: String
        ) = viewModelFactory {
            initializer { LogcatViewModel(logcatManager, projectRepository, projectId) }
        }
    }
}
