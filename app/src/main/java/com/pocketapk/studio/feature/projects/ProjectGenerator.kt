package com.pocketapk.studio.feature.projects

import com.pocketapk.studio.core.common.AppError
import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.common.appResult
import com.pocketapk.studio.core.filesystem.FileRepository
import com.pocketapk.studio.core.filesystem.LocalFileRepository
import com.pocketapk.studio.core.filesystem.LocalProjectRepository
import com.pocketapk.studio.core.filesystem.NewProjectSpec
import com.pocketapk.studio.core.filesystem.ProjectRepository
import com.pocketapk.studio.core.model.Project
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Writes the on-disk project scaffold produced by [ProjectTemplates] into
 * the new project's directory.
 *
 * This is the real "Create Project" implementation — every file is written
 * to disk, so a subsequent Build can pick it up.
 */
class ProjectGenerator(
    private val projectRepository: ProjectRepository
) {
    suspend fun generate(project: Project): AppResult<Unit> = withContext(Dispatchers.IO) {
        appResult {
            require(projectRepository is LocalProjectRepository) {
                "V1 supports only the local project repository"
            }
            val rootDir = File(projectRepository.projectRootPath(project))
            require(rootDir.exists() && rootDir.isDirectory) {
                "Project directory missing: ${rootDir.absolutePath}"
            }
            val template = ProjectTemplates.byKind(project.template)
            val files = template.files(project)
            val fileRepo: FileRepository = LocalFileRepository(rootDir)
            for (file in files) {
                fileRepo.writeText(file.relativePath, file.content)
            }
        }
    }
}
