package com.pocketapk.studio.core.filesystem

import com.pocketapk.studio.core.common.AppError
import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.model.Project
import com.pocketapk.studio.core.model.ProjectFile
import com.pocketapk.studio.core.model.ProjectSettings

/**
 * The single source of truth for project metadata.
 *
 * ViewModels and feature modules MUST depend on this interface — never on
 * concrete filesystem classes. This lets us later back the project list by
 * SAF / cloud / ZIP without rewriting call-sites.
 */
interface ProjectRepository {
    /** Returns the list of projects sorted by lastOpenedAtMs desc. */
    fun observeProjects(): kotlinx.coroutines.flow.Flow<List<Project>>

    /** Returns the project with the given id, or null. */
    suspend fun getProject(id: String): Project?

    /** Creates and persists a new project from the given spec. */
    suspend fun createProject(spec: NewProjectSpec): AppResult<Project>

    /** Updates lastOpenedAtMs and persists. */
    suspend fun touchProject(id: String)

    /** Deletes the project entirely (directory + metadata). */
    suspend fun deleteProject(id: String): AppResult<Unit>

    /** Absolute on-disk path of the project root. */
    fun projectRootPath(project: Project): String

    /** Reads the per-project settings (or returns defaults). */
    suspend fun loadSettings(id: String): ProjectSettings

    /** Persists per-project settings. */
    suspend fun saveSettings(id: String, settings: ProjectSettings)
}

/**
 * The specification used to create a new project. Mirrors the New Project
 * form exactly.
 */
data class NewProjectSpec(
    val name: String,
    val packageName: String,
    val language: com.pocketapk.studio.core.model.SourceLanguage,
    val ui: com.pocketapk.studio.core.model.UiTechnology,
    val template: com.pocketapk.studio.core.model.ProjectTemplateKind,
    val minSdk: Int,
    val targetSdk: Int
)
