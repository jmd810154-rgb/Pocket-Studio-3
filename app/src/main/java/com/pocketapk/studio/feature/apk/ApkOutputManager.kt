package com.pocketapk.studio.feature.apk

import android.content.Intent
import androidx.core.content.FileProvider
import com.pocketapk.studio.core.common.AppConstants
import com.pocketapk.studio.core.common.AppError
import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.common.appResult
import com.pocketapk.studio.core.filesystem.ProjectRepository
import com.pocketapk.studio.core.model.Project
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Manages the catalog of built APKs per project.
 *
 * - Persists copies of successful builds into a stable location
 *   (`<filesDir>/apk_outputs/<projectId>/`).
 * - Exposes share / export via Android's standard share-sheet.
 */
class ApkOutputManager(
    private val outputsRoot: File,
    private val projectRepository: ProjectRepository
) {
    suspend fun listForProject(projectId: String): List<ApkInfo> = withContext(Dispatchers.IO) {
        val dir = File(outputsRoot, projectId)
        if (!dir.exists()) return@withContext emptyList()
        dir.listFiles().orEmpty()
            .filter { it.isFile && it.extension.equals("apk", ignoreCase = true) }
            .sortedByDescending { it.lastModified() }
            .map { f ->
                ApkInfo(
                    file = f,
                    sizeBytes = f.length(),
                    createdAtMs = f.lastModified(),
                    projectId = projectId
                )
            }
    }

    /** Copies a freshly built APK from the project's build/ folder into
     *  the stable APK output directory. */
    suspend fun captureBuiltApk(projectId: String): AppResult<ApkInfo> = withContext(Dispatchers.IO) {
        appResult {
            val project = projectRepository.getProject(projectId)
                ?: throw AppError.InvalidProject(listOf("Project not found: $projectId"))
            val src = File(projectRepository.projectRootPath(project) +
                File.separator + AppConstants.DEBUG_APK_RELATIVE_PATH.replace('/', File.separatorChar))
            require(src.exists()) { "Built APK not found at ${src.absolutePath}" }
            val dir = File(outputsRoot, projectId).apply { mkdirs() }
            val name = "${project.name.replace(' ', '_')}-debug-${src.lastModified()}.apk"
            val dst = File(dir, name)
            src.copyTo(dst, overwrite = true)
            ApkInfo(
                file = dst,
                sizeBytes = dst.length(),
                createdAtMs = dst.lastModified(),
                projectId = projectId
            )
        }
    }

    suspend fun delete(info: ApkInfo): AppResult<Unit> = withContext(Dispatchers.IO) {
        appResult { info.file.delete() }
    }

    /** Builds a share intent for the given APK. The caller Activity should
     *  launch this via startActivity with a chooser. */
    fun shareIntent(info: ApkInfo, context: android.content.Context): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            info.file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}

data class ApkInfo(
    val file: File,
    val sizeBytes: Long,
    val createdAtMs: Long,
    val projectId: String
)
