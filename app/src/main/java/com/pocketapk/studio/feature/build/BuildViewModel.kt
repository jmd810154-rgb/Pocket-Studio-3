package com.pocketapk.studio.feature.build

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pocketapk.studio.buildengine.BuildEngine
import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.model.BuildConsoleLine
import com.pocketapk.studio.core.model.BuildStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class BuildUiState(
    val status: BuildStatus = BuildStatus.Idle,
    val console: List<BuildConsoleLine> = emptyList(),
    val isBuilding: Boolean = false
)

class BuildViewModel(
    private val buildEngine: BuildEngine,
    private val projectId: String
) : ViewModel() {

    private val _state = MutableStateFlow(BuildUiState())
    val state: StateFlow<BuildUiState> = _state.asStateFlow()

    init {
        buildEngine.observeBuildStatus(projectId)
            .onEach { status ->
                _state.value = _state.value.copy(
                    status = status,
                    isBuilding = status is BuildStatus.Preparing || status is BuildStatus.Running
                )
            }
            .launchIn(viewModelScope)

        buildEngine.observeBuildConsole(projectId)
            .onEach { lines -> _state.value = _state.value.copy(console = lines) }
            .launchIn(viewModelScope)
    }

    fun buildDebug() {
        if (_state.value.isBuilding) return
        _state.value = _state.value.copy(isBuilding = true)
        viewModelScope.launch {
            val result = buildEngine.buildDebug(projectId)
            if (result is AppResult.Failure) {
                _state.value = _state.value.copy(isBuilding = false)
            }
        }
    }

    fun cancelBuild() {
        viewModelScope.launch { buildEngine.cancelBuild(projectId) }
    }

    companion object {
        fun factory(buildEngine: BuildEngine, projectId: String) = viewModelFactory {
            initializer { BuildViewModel(buildEngine, projectId) }
        }
    }
}
