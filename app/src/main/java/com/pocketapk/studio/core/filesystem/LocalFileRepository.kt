package com.pocketapk.studio.core.filesystem

import com.pocketapk.studio.core.common.AppError
import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.common.appResult
import com.pocketapk.studio.core.model.ProjectFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Filesystem-backed implementation of [FileRepository] operating on a single
 * open project directory in app-private storage.
 */
class LocalFileRepository(
    private val projectRoot: File
) : FileRepository {

    override suspend fun listTree(): AppResult<ProjectFile.Dir> =
        withContext(Dispatchers.IO) {
            appResult { buildTree(projectRoot, projectRoot) }
        }

    override suspend fun listChildren(dirRelativePath: String): AppResult<List<ProjectFile>> =
        withContext(Dispatchers.IO) {
            appResult {
                val dir = resolve(dirRelativePath)
                require(dir.isDirectory) { "Not a directory: $dirRelativePath" }
                dir.listFiles().orEmpty()
                    .filterNot { it.name == ".pocketapk" || it.name == "build" || it.name == ".gradle" }
                    .map { it.toProjectFile(projectRoot) }
                    .sortedWith(directoryFirstThenByName())
            }
        }

    override suspend fun readText(fileRelativePath: String): AppResult<String> =
        withContext(Dispatchers.IO) {
            appResult {
                val file = resolve(fileRelativePath)
                require(file.isFile) { "Not a file: $fileRelativePath" }
                file.readText()
            }
        }

    override suspend fun writeText(fileRelativePath: String, text: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            appResult {
                val file = resolve(fileRelativePath)
                file.parentFile?.mkdirs()
                file.writeText(text)
            }
        }

    override suspend fun createDirectory(relativePath: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            appResult { resolve(relativePath).mkdirs() }
        }

    override suspend fun createFile(relativePath: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            appResult {
                val file = resolve(relativePath)
                file.parentFile?.mkdirs()
                file.createNewFile()
            }
        }

    override suspend fun rename(fromRelative: String, toRelative: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            appResult {
                val from = resolve(fromRelative)
                val to = resolve(toRelative)
                require(from.exists()) { "Source does not exist: $fromRelative" }
                require(!to.exists()) { "Destination already exists: $toRelative" }
                to.parentFile?.mkdirs()
                if (!from.renameTo(to)) {
                    throw AppError.Generic(
                        IllegalStateException("Rename failed: $fromRelative -> $toRelative")
                    )
                }
            }
        }

    override suspend fun delete(relativePath: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            appResult {
                val target = resolve(relativePath)
                if (target.exists()) target.deleteRecursively()
            }
        }

    override suspend fun copy(fromRelative: String, toRelative: String): AppResult<Unit> =
        withContext(Dispatchers.IO) {
            appResult {
                val from = resolve(fromRelative)
                val to = resolve(toRelative)
                require(from.exists()) { "Source does not exist: $fromRelative" }
                require(!to.exists()) { "Destination already exists: $toRelative" }
                to.parentFile?.mkdirs()
                if (from.isDirectory) from.copyRecursively(to, overwrite = false)
                else from.copyTo(to, overwrite = false)
            }
        }

    override suspend fun exists(relativePath: String): Boolean =
        withContext(Dispatchers.IO) { resolve(relativePath).exists() }

    override fun absolutePath(relativePath: String): String =
        resolve(relativePath).absolutePath

    // --- internals -------------------------------------------------------

    private fun resolve(relativePath: String): File {
        // Block path traversal — never let a relative path escape projectRoot.
        val normalised = File(relativePath).canonicalPath.removePrefix(File.separator)
        val resolved = File(projectRoot, normalised).canonicalFile
        if (!resolved.canonicalPath.startsWith(projectRoot.canonicalPath)) {
            throw SecurityException("Path traversal blocked: $relativePath")
        }
        return resolved
    }

    private fun buildTree(dir: File, root: File): ProjectFile.Dir {
        val children = dir.listFiles().orEmpty()
            .filterNot { it.name == ".pocketapk" || it.name == "build" || it.name == ".gradle" }
            .map { child ->
                if (child.isDirectory) buildTree(child, root)
                else child.toProjectFile(root)
            }
            .sortedWith(directoryFirstThenByName())
        return ProjectFile.Dir(
            name = dir.name,
            absolutePath = dir.absolutePath,
            relativePath = dir.relativeTo(root).path.replace(File.separatorChar, '/'),
            children = children
        )
    }

    private fun File.toProjectFile(root: File): ProjectFile.File =
        ProjectFile.File(
            name = name,
            absolutePath = absolutePath,
            relativePath = relativeTo(root).path.replace(File.separatorChar, '/'),
            sizeBytes = if (isFile) length() else 0L,
            lastModifiedMs = lastModified()
        )

    private fun directoryFirstThenByName(): Comparator<ProjectFile> =
        compareByDescending<ProjectFile> { it.isDirectory }.thenBy { it.name }
}
