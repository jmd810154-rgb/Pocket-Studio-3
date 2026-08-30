package com.pocketapk.studio.core.filesystem

import com.pocketapk.studio.core.common.AppResult
import com.pocketapk.studio.core.model.ProjectFile

/**
 * Abstraction over the file system of a single open project.
 *
 * The Code Editor and File Explorer depend ONLY on this interface. The
 * concrete implementation is [LocalFileRepository], which uses app-private
 * storage (and SAF for imports/exports). This split is what lets us add
 * cloud-backed or ZIP-backed projects later without rewriting features.
 */
interface FileRepository {
    /** Returns the recursive tree rooted at the project directory. */
    suspend fun listTree(): AppResult<ProjectFile.Dir>

    /** Returns the direct children of a directory. */
    suspend fun listChildren(dirRelativePath: String): AppResult<List<ProjectFile>>

    /** Reads the text contents of a file. */
    suspend fun readText(fileRelativePath: String): AppResult<String>

    /** Writes text to a file (creates parents if needed). */
    suspend fun writeText(fileRelativePath: String, text: String): AppResult<Unit>

    /** Creates a new directory. */
    suspend fun createDirectory(relativePath: String): AppResult<Unit>

    /** Creates an empty file (or truncates if it exists). */
    suspend fun createFile(relativePath: String): AppResult<Unit>

    /** Renames or moves a file/directory. */
    suspend fun rename(fromRelative: String, toRelative: String): AppResult<Unit>

    /** Deletes a file or directory recursively. */
    suspend fun delete(relativePath: String): AppResult<Unit>

    /** Copies a file or directory tree. */
    suspend fun copy(fromRelative: String, toRelative: String): AppResult<Unit>

    /** Returns true if a file or directory exists at the relative path. */
    suspend fun exists(relativePath: String): Boolean

    /** Returns the absolute on-disk path of a project-relative path. */
    fun absolutePath(relativePath: String): String
}
