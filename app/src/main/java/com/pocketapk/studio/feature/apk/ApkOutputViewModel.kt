package com.pocketapk.studio.feature.apk

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.buildengine.BuildEngine
import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.filesystem.ProjectRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ApkOutputUiState(
    val apks: List<ApkInfo> = emptyList(),
    val isLoading: Boolean = false,
    val packageName: String? = null
)

class ApkOutputViewModel(
    private val apkOutputManager: ApkOutputManager,
    private val apkInstaller: ApkInstaller,
    private val projectRepository: ProjectRepository,
    private val buildEngine: BuildEngine,
    private val projectId: String
) : ViewModel() {

    private val _state = MutableStateFlow(ApkOutputUiState())
    val state: StateFlow<ApkOutputUiState> = _state.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            val project = projectRepository.getProject(projectId)
            _state.value = _state.value.copy(packageName = project?.packageName)
        }
    }

    fun load() {
        _state.value = _state.value.copy(isLoading = true)
        viewModelScope.launch {
            val apks = apkOutputManager.listForProject(projectId)
            _state.value = _state.value.copy(apks = apks, isLoading = false)
        }
    }

    fun captureCurrent() = viewModelScope.launch {
        val res = apkOutputManager.captureBuiltApk(projectId)
        if (res is AppResult.Success) load()
    }

    fun install(info: ApkInfo) = viewModelScope.launch {
        apkInstaller.install(info.file)
    }

    fun delete(info: ApkInfo) = viewModelScope.launch {
        apkOutputManager.delete(info)
        load()
    }

    companion object {
        fun factory(
            apkOutputManager: ApkOutputManager,
            apkInstaller: ApkInstaller,
            projectRepository: ProjectRepository,
            buildEngine: BuildEngine,
            projectId: String
        ) = viewModelFactory {
            initializer { ApkOutputViewModel(apkOutputManager, apkInstaller, projectRepository, buildEngine, projectId) }
        }
    }
}
