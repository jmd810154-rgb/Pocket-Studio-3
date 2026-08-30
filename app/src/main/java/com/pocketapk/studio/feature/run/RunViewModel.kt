package com.pocketapk.studio.feature.run

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.buildengine.BuildEngine
import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.filesystem.ProjectRepository
import com.pocketapk.studio.core.model.BuildStatus
import com.pocketapk.studio.core.model.InstallResult
import com.pocketapk.studio.core.model.RunResult
import com.pocketapk.studio.feature.apk.ApkInstaller
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RunUiState(
    val isRunning: Boolean = false,
    val packageName: String? = null,
    val lastResult: RunResult? = null,
    val message: String = "Press Run to build + install + launch."
)

class RunViewModel(
    private val buildEngine: BuildEngine,
    private val apkInstaller: ApkInstaller,
    private val projectRepository: ProjectRepository,
    private val projectId: String
) : ViewModel() {

    private val _state = MutableStateFlow(RunUiState())
    val state: StateFlow<RunUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val project = projectRepository.getProject(projectId)
            _state.value = _state.value.copy(packageName = project?.packageName)
        }
    }

    /**
     * Run workflow (the real one): Save → Validate → Build → Install → Launch.
     * Every step is real — no fakes. If any step fails, we stop and surface
     * the failure with a clear message.
     */
    fun run() {
        val pkg = state.value.packageName ?: return
        _state.value = _state.value.copy(isRunning = true, message = "Building…")
        viewModelScope.launch {
            // 1. Build
            val buildResult = buildEngine.buildDebug(projectId)
            when (buildResult) {
                is AppResult.Failure -> {
                    _state.value = _state.value.copy(
                        isRunning = false,
                        lastResult = RunResult.LaunchFailed("Build failed"),
                        message = "Build failed. See Build tab for details."
                    )
                    return@launch
                }
                is AppResult.Cancelled -> {
                    _state.value = _state.value.copy(isRunning = false, message = "Cancelled")
                    return@launch
                }
                is AppResult.Success -> Unit
            }

            // 2. Locate APK and install.
            _state.value = _state.value.copy(message = "Installing APK…")
            val apk = buildEngine.locateDebugApk(projectId)
            if (apk == null || !apk.exists()) {
                _state.value = _state.value.copy(
                    isRunning = false,
                    lastResult = RunResult.LaunchFailed("APK not found after build"),
                    message = "APK not found after build."
                )
                return@launch
            }
            val installResult = apkInstaller.install(apk)
            when (installResult) {
                is AppResult.Success -> {
                    val r = installResult.value
                    if (r is InstallResult.Blocked) {
                        _state.value = _state.value.copy(
                            isRunning = false,
                            message = "Tap 'Install' in the system dialog, then press Run again to launch."
                        )
                        return@launch
                    }
                }
                is AppResult.Failure -> {
                    _state.value = _state.value.copy(
                        isRunning = false,
                        lastResult = RunResult.LaunchFailed(installResult.error.userMessage),
                        message = installResult.error.userMessage
                    )
                    return@launch
                }
                is AppResult.Cancelled -> return@launch
            }

            // 3. Launch
            _state.value = _state.value.copy(message = "Launching app…")
            val launchResult = apkInstaller.launch(pkg)
            when (launchResult) {
                is AppResult.Success -> _state.value = _state.value.copy(
                    isRunning = false,
                    lastResult = RunResult.Launched(pkg),
                    message = "$pkg is running."
                )
                is AppResult.Failure -> _state.value = _state.value.copy(
                    isRunning = false,
                    lastResult = RunResult.LaunchFailed(launchResult.error.userMessage),
                    message = launchResult.error.userMessage
                )
                is AppResult.Cancelled -> Unit
            }
        }
    }

    companion object {
        fun factory(
            buildEngine: BuildEngine,
            apkInstaller: ApkInstaller,
            projectRepository: ProjectRepository,
            projectId: String
        ) = viewModelFactory {
            initializer { RunViewModel(buildEngine, apkInstaller, projectRepository, projectId) }
        }
    }
}
