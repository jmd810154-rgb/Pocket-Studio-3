package com.pocketapk.studio.core.filesystem

import com.pocketapk.studio.core.common.AppConstants
import com.pocketapk.studio.core.common.AppError
import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.common.appResult
import com.pocketapk.studio.core.model.Project
import com.pocketapk.studio.core.model.ProjectFile
import com.pocketapk.studio.core.model.ProjectSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/**
 * Filesystem-backed implementation of [ProjectRepository].
 *
 * Project root layout:
 *   <appFilesDir>/projects/<id>/
 *     ├── .pocketapk/project.json        — Project metadata
 *     ├── .pocketapk/settings.json        — ProjectSettings
 *     ├── settings.gradle.kts            — generated project files
 *     ├── build.gradle.kts
 *     ├── gradle.properties
 *     └── app/...
 */
class LocalProjectRepository(
    private val rootDir: File,
    private val json: Json
) : ProjectRepository {

    private val projectsFlow = MutableStateFlow<List<Project>>(emptyList())
    private val projectsDir = File(rootDir, AppConstants.PROJECTS_DIR)

    init {
        // Make sure the projects directory exists before we try to list it.
        if (!projectsDir.exists()) {
            projectsDir.mkdirs()
        }
    }

    /** Called once at app start to hydrate the in-memory list. */
    suspend fun load() = withContext(Dispatchers.IO) {
        val list = projectsDir.listFiles().orEmpty()
            .mapNotNull { dir -> readMetadata(dir) }
            .sortedByDescending { it.lastOpenedAtMs }
        projectsFlow.value = list
    }

    override fun observeProjects(): Flow<List<Project>> = projectsFlow.asStateFlow()

    override suspend fun getProject(id: String): Project? = withContext(Dispatchers.IO) {
        val dir = File(projectsDir, id)
        if (!dir.exists()) return@withContext null
        readMetadata(dir)
    }

    override suspend fun createProject(spec: NewProjectSpec): AppResult<Project> =
        withContext(Dispatchers.IO) {
            appResult {
                require(spec.name.isNotBlank()) { "Project name must not be blank" }
                require(spec.packageName.matches(PACKAGE_NAME_REGEX)) {
                    "Invalid package name: ${spec.packageName}"
                }
                val id = UUID.randomUUID().toString()
                val now = System.currentTimeMillis()
                val project = Project(
                    id = id,
                    name = spec.name,
                    packageName = spec.packageName,
                    language = spec.language,
                    ui = spec.ui,
                    template = spec.template,
                    minSdk = spec.minSdk,
                    targetSdk = spec.targetSdk,
                    createdAtMs = now,
                    lastOpenedAtMs = now
                )
                val projectDir = File(projectsDir, id)
                projectDir.mkdirs()
                writeMetadata(projectDir, project)
                writeSettings(projectDir, ProjectSettings())
                projectsFlow.value = (projectsFlow.value + project)
                    .sortedByDescending { it.lastOpenedAtMs }
                project
            }.let { result ->
                // If anything threw, surface it as a typed error.
                when (result) {
                    is AppResult.Success -> result
                    is AppResult.Failure -> result
                    is AppResult.Cancelled -> result
                }
            }
        }

    override suspend fun touchProject(id: String) = withContext(Dispatchers.IO) {
        val dir = File(projectsDir, id)
        val current = readMetadata(dir) ?: return@withContext
        val updated = current.copy(lastOpenedAtMs = System.currentTimeMillis())
        writeMetadata(dir, updated)
        projectsFlow.value = projectsFlow.value.map { if (it.id == id) updated else it }
            .sortedByDescending { it.lastOpenedAtMs }
    }

    override suspend fun deleteProject(id: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            appResult {
                val dir = File(projectsDir, id)
                if (dir.exists()) dir.deleteRecursively()
                projectsFlow.value = projectsFlow.value.filterNot { it.id == id }
            }
        }

    override fun projectRootPath(project: Project): String =
        File(projectsDir, project.id).absolutePath

    override suspend fun loadSettings(id: String): ProjectSettings =
        withContext(Dispatchers.IO) {
            val file = settingsFile(File(projectsDir, id))
            if (!file.exists()) return@withContext ProjectSettings()
            runCatching { json.decodeFromString(ProjectSettings.serializer(), file.readText()) }
                .getOrDefault(ProjectSettings())
        }

    override suspend fun saveSettings(id: String, settings: ProjectSettings) =
        withContext(Dispatchers.IO) {
            writeSettings(File(projectsDir, id), settings)
        }

    // --- internals -------------------------------------------------------

    private fun metadataFile(projectDir: File) =
        File(projectDir, ".pocketapk/project.json")

    private fun settingsFile(projectDir: File) =
        File(projectDir, ".pocketapk/settings.json")

    private fun readMetadata(projectDir: File): Project? {
        if (!projectDir.isDirectory) return null
        val f = metadataFile(projectDir)
        if (!f.exists()) return null
        return runCatching {
            json.decodeFromString(Project.serializer(), f.readText())
        }.getOrNull()
    }

    private fun writeMetadata(projectDir: File, project: Project) {
        val f = metadataFile(projectDir)
        f.parentFile?.mkdirs()
        f.writeText(json.encodeToString(Project.serializer(), project))
    }

    private fun writeSettings(projectDir: File, settings: ProjectSettings) {
        val f = settingsFile(projectDir)
        f.parentFile?.mkdirs()
        f.writeText(json.encodeToString(ProjectSettings.serializer(), settings))
    }

    companion object {
        // Per Android docs: package names must start with a letter, contain
        // only letters/digits/underscore/dot, and have at least one dot.
        private val PACKAGE_NAME_REGEX =
            Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")
    }
}
