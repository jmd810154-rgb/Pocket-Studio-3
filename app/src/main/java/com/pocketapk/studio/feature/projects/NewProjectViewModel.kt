package com.pocketapk.studio.feature.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.core.common.AppError
import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.filesystem.NewProjectSpec
import com.pocketapk.studio.core.filesystem.ProjectRepository
import com.pocketapk.studio.core.model.Project
import com.pocketapk.studio.core.model.ProjectTemplateKind
import com.pocketapk.studio.core.model.SourceLanguage
import com.pocketapk.studio.core.model.UiTechnology
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NewProjectUiState(
    val name: String = "My Application",
    val packageName: String = "com.example.myapplication",
    val language: SourceLanguage = SourceLanguage.KOTLIN,
    val template: ProjectTemplateKind = ProjectTemplateKind.EMPTY_KOTLIN_APP,
    val minSdk: Int = 24,
    val targetSdk: Int = 34,
    val isCreating: Boolean = false,
    val error: AppError? = null,
    val createdProjectId: String? = null
)

class NewProjectViewModel(
    private val projectRepository: ProjectRepository,
    private val projectGenerator: ProjectGenerator
) : ViewModel() {

    private val _state = MutableStateFlow(NewProjectUiState())
    val state: StateFlow<NewProjectUiState> = _state.asStateFlow()

    fun onNameChange(name: String) = _state.update { it.copy(name = name, error = null) }

    fun onPackageChange(packageName: String) =
        _state.update { it.copy(packageName = packageName, error = null) }

    fun onLanguageChange(language: SourceLanguage) = _state.update {
        val newTemplate = when (language) {
            SourceLanguage.KOTLIN -> ProjectTemplateKind.EMPTY_KOTLIN_APP
            SourceLanguage.JAVA -> ProjectTemplateKind.EMPTY_JAVA_APP
        }
        it.copy(language = language, template = newTemplate)
    }

    fun onTemplateChange(template: ProjectTemplateKind) = _state.update {
        val newLanguage = when (template) {
            ProjectTemplateKind.EMPTY_KOTLIN_APP,
            ProjectTemplateKind.BASIC_XML_UI_APP -> SourceLanguage.KOTLIN
            ProjectTemplateKind.EMPTY_JAVA_APP -> SourceLanguage.JAVA
        }
        it.copy(template = template, language = newLanguage)
    }

    fun onMinSdkChange(sdk: Int) = _state.update { it.copy(minSdk = sdk) }

    fun onTargetSdkChange(sdk: Int) = _state.update { it.copy(targetSdk = sdk) }

    fun create() {
        val current = _state.value
        if (current.isCreating) return
        _state.update { it.copy(isCreating = true, error = null) }
        viewModelScope.launch {
            val spec = NewProjectSpec(
                name = current.name.trim(),
                packageName = current.packageName.trim(),
                language = current.language,
                ui = UiTechnology.XML_VIEWS,
                template = current.template,
                minSdk = current.minSdk,
                targetSdk = current.targetSdk
            )
            // Step 1: persist project metadata.
            val created = projectRepository.createProject(spec)
            when (created) {
                is AppResult.Success -> {
                    // Step 2: write the project files to disk from the template.
                    val gen = projectGenerator.generate(created.value)
                    when (gen) {
                        is AppResult.Success -> _state.update {
                            it.copy(isCreating = false, createdProjectId = created.value.id)
                        }
                        is AppResult.Failure -> {
                            // Roll back metadata on generation failure.
                            projectRepository.deleteProject(created.value.id)
                            _state.update { it.copy(isCreating = false, error = gen.error) }
                        }
                        is AppResult.Cancelled -> Unit
                    }
                }
                is AppResult.Failure -> _state.update {
                    it.copy(isCreating = false, error = created.error)
                }
                is AppResult.Cancelled -> Unit
            }
        }
    }

    companion object {
        fun factory(
            projectRepository: ProjectRepository,
            projectGenerator: ProjectGenerator
        ) = viewModelFactory {
            initializer { NewProjectViewModel(projectRepository, projectGenerator) }
        }
    }
}
