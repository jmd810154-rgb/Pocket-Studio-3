package com.pocketapk.studio.core.model

import kotlinx.serialization.Serializable

/**
 * A node in the project file tree.
 *
 * Note: this is the in-memory representation used by the File Explorer
 * and the Code Editor. It is NOT a wrapper around java.io.File — that is
 * the job of [com.pocketapk.studio.core.filesystem.FileRepository], which
 * is the only module allowed to touch real file paths.
 */
@Serializable
sealed class ProjectFile {
    abstract val name: String
    abstract val absolutePath: String
    abstract val relativePath: String
    abstract val isDirectory: Boolean

    @Serializable
    data class Dir(
        override val name: String,
        override val absolutePath: String,
        override val relativePath: String,
        val children: List<ProjectFile> = emptyList()
    ) : ProjectFile() {
        override val isDirectory: Boolean = true
    }

    @Serializable
    data class File(
        override val name: String,
        override val absolutePath: String,
        override val relativePath: String,
        val sizeBytes: Long,
        val lastModifiedMs: Long
    ) : ProjectFile() {
        override val isDirectory: Boolean = false

        /** Lowercased extension without the leading dot. */
        val extension: String
            get() = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()

        /** True for files we know how to syntax-highlight in the editor. */
        val isEditable: Boolean
            get() = extension in EDITABLE_EXTENSIONS

        /** File type label rendered in the file explorer. */
        val typeLabel: String
            get() = when (extension) {
                "kt" -> "Kotlin"
                "java" -> "Java"
                "xml" -> "XML"
                "kts" -> "Gradle Kotlin DSL"
                "gradle" -> "Gradle"
                "json" -> "JSON"
                "properties" -> "Properties"
                "toml" -> "TOML"
                "md" -> "Markdown"
                "txt" -> "Text"
                else -> extension.uppercase().ifEmpty { "FILE" }
            }

        companion object {
            val EDITABLE_EXTENSIONS = setOf(
                "kt", "java", "xml", "kts", "gradle", "json", "properties", "txt", "md", "toml"
            )
        }
    }
}
