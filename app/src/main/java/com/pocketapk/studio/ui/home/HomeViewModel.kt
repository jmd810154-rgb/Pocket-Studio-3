package com.pocketapk.studio.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.core.filesystem.ProjectRepository
import com.pocketapk.studio.core.model.Project
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val projects: List<Project> = emptyList(),
    val isLoading: Boolean = true,
    val storageAvailableBytes: Long = 0L
)

class HomeViewModel(
    private val projectRepository: ProjectRepository
) : ViewModel() {

    private val storageFlow = MutableStateFlow(0L)

    val state: StateFlow<HomeUiState> = projectRepository.observeProjects()
        .let { upstream ->
            kotlinx.coroutines.flow.combine(upstream, storageFlow) { projects, storage ->
                HomeUiState(projects = projects, isLoading = false, storageAvailableBytes = storage)
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = HomeUiState()
            )
        }

    init {
        refreshStorage()
    }

    fun refreshStorage() = viewModelScope.launch {
        val stat = android.os.StatFs(android.os.Environment.getDataDirectory().absolutePath)
        storageFlow.value = stat.availableBytes
    }

    fun deleteProject(id: String) = viewModelScope.launch {
        projectRepository.deleteProject(id)
    }

    companion object {
        fun factory(projectRepository: ProjectRepository) = viewModelFactory {
            initializer { HomeViewModel(projectRepository) }
        }
    }
}
