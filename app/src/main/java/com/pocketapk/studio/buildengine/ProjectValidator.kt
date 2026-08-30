package com.pocketapk.studio.buildengine

import com.pocketapk.studio.core.common.AppError
import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.common.appResult
import com.pocketapk.studio.core.filesystem.LocalFileRepository
import com.pocketapk.studio.core.filesystem.ProjectRepository
import com.pocketapk.studio.core.model.Project
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Pre-build validation. Catches obviously broken projects BEFORE we spend
 * 30 seconds spinning up Gradle — a real user-experience win on a phone.
 *
 * The validator MUST NOT block legitimate projects: it only fails on
 * hard-missing requirements (no settings.gradle, no app module, etc.).
 */
class ProjectValidator(
    private val projectRepository: ProjectRepository
) {

    suspend fun validate(projectId: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        appResult {
            val project = projectRepository.getProject(projectId)
                ?: throw AppError.InvalidProject(listOf("Project not found: $projectId"))
            val root = File(projectRepository.projectRootPath(project))
            require(root.isDirectory) { "Project directory missing" }
            val fileRepo = LocalFileRepository(root)

            val problems = mutableListOf<String>()

            // Required files
            listOf("settings.gradle.kts", "build.gradle.kts", "gradle.properties").forEach { f ->
                if (!fileRepo.exists(f)) problems.add("Missing: $f")
            }
            // Required app-module files
            listOf(
                "app/build.gradle.kts",
                "app/src/main/AndroidManifest.xml"
            ).forEach { f ->
                if (!fileRepo.exists(f)) problems.add("Missing: $f")
            }
            // Source directory
            val srcDir = "app/src/main/java/${project.packageName.replace('.', '/')}"
            if (!fileRepo.exists(srcDir)) problems.add("Missing source directory: $srcDir")
            else {
                // Look for MainActivity.kt / .java
                val ktPath = "$srcDir/MainActivity.kt"
                val javaPath = "$srcDir/MainActivity.java"
                if (!fileRepo.exists(ktPath) && !fileRepo.exists(javaPath)) {
                    problems.add("MainActivity source file missing under $srcDir")
                }
            }
            // Required SDK on project's min/target
            if (project.minSdk < 21 || project.minSdk > 34) {
                problems.add("minSdk ${project.minSdk} is outside the supported range [21, 34].")
            }
            if (project.targetSdk < project.minSdk || project.targetSdk > 34) {
                problems.add("targetSdk ${project.targetSdk} is invalid.")
            }

            if (problems.isNotEmpty()) throw AppError.InvalidProject(problems)
        }
    }
}
