package com.pocketapk.studio.core.preferences

import kotlinx.coroutines.flow.Flow

/**
 * User preferences surfaced on the Settings screen. Kept lightweight via
 * DataStore. These are app-wide preferences — per-project overrides live
 * in [com.pocketapk.studio.core.model.ProjectSettings].
 */
data class AppPreferences(
    val editorFontSizeSp: Int = 13,
    val tabWidthSpaces: Int = 4,
    val showLineNumbers: Boolean = true,
    val wordWrap: Boolean = false,
    val autoSave: Boolean = true,
    val syntaxHighlightingEnabled: Boolean = true,
    val buildVerbosity: BuildVerbosity = BuildVerbosity.NORMAL,
    val darkTheme: Boolean = true,
    val firstRunCompleted: Boolean = false,
    val projectsRootUri: String? = null
) {
    enum class BuildVerbosity { QUIET, NORMAL, VERBOSE }
}

/**
 * Read/write app preferences.
 */
interface PreferencesRepository {
    fun observe(): Flow<AppPreferences>
    suspend fun update(transform: (AppPreferences) -> AppPreferences)
    suspend fun setEditorFontSizeSp(size: Int)
    suspend fun setTabWidthSpaces(spaces: Int)
    suspend fun setShowLineNumbers(show: Boolean)
    suspend fun setWordWrap(wrap: Boolean)
    suspend fun setAutoSave(enabled: Boolean)
    suspend fun setSyntaxHighlightingEnabled(enabled: Boolean)
    suspend fun setBuildVerbosity(verbosity: AppPreferences.BuildVerbosity)
    suspend fun setDarkTheme(enabled: Boolean)
    suspend fun setFirstRunCompleted(completed: Boolean)
    suspend fun setProjectsRootUri(uri: String?)
}
