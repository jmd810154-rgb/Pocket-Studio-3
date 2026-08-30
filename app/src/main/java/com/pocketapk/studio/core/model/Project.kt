package com.pocketapk.studio.core.model

import kotlinx.serialization.Serializable

/**
 * The programming language used for a project's source files.
 */
@Serializable
enum class SourceLanguage { KOTLIN, JAVA }

/**
 * UI technology choice for the generated Android project.
 */
@Serializable
enum class UiTechnology { XML_VIEWS }

/**
 * The kind of project template the user picked at creation time.
 */
@Serializable
enum class ProjectTemplateKind {
    EMPTY_KOTLIN_APP,
    EMPTY_JAVA_APP,
    BASIC_XML_UI_APP
}

/**
 * A user-created Pocket APK Studio project.
 *
 * Immutable by design: every mutation produces a new copy, so ViewModels can
 * safely expose the model to Compose without defensive copies.
 */
@Serializable
data class Project(
    /** Stable UUID, used as directory name and database key. */
    val id: String,
    /** Human-readable project name (e.g. "My Application"). */
    val name: String,
    /** Java-style package name (e.g. "com.example.myapplication"). */
    val packageName: String,
    /** Source language for MainActivity. */
    val language: SourceLanguage,
    /** UI technology. (V1 supports only XML Views.) */
    val ui: UiTechnology,
    /** Template kind the project was created from. */
    val template: ProjectTemplateKind,
    /** Minimum SDK the project targets (compileSdk is fixed at app level). */
    val minSdk: Int,
    /** Target SDK the project targets. */
    val targetSdk: Int,
    /** ISO-8601 timestamp (ms) of creation. */
    val createdAtMs: Long,
    /** ISO-8601 timestamp (ms) of last open. */
    val lastOpenedAtMs: Long
) {
    /**
     * The on-disk directory name of this project, derived from the id.
     * Always relative to [com.pocketapk.studio.core.common.AppConstants.PROJECTS_DIR].
     */
    val dirName: String get() = id

    /** Path of MainActivity source, relative to project root. */
    val mainActivityRelativePath: String
        get() = when (language) {
            SourceLanguage.KOTLIN ->
                "app/src/main/java/${packageName.replace('.', '/')}/MainActivity.kt"
            SourceLanguage.JAVA ->
                "app/src/main/java/${packageName.replace('.', '/')}/MainActivity.java"
        }
}

/**
 * User-tunable settings attached to a project (font size, etc.). Kept small
 * and serializable so we can store it next to the project on disk.
 */
@Serializable
data class ProjectSettings(
    val editorFontSizeSp: Int = 13,
    val tabWidthSpaces: Int = 4,
    val showLineNumbers: Boolean = true,
    val wordWrap: Boolean = false,
    val autoSave: Boolean = true,
    val syntaxHighlightingEnabled: Boolean = true
)
