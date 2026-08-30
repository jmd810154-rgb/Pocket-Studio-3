package com.pocketapk.studio.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pocketapk_studio_prefs"
)

/**
 * DataStore-backed implementation of [PreferencesRepository].
 *
 * Keys are kept private so callers can't accidentally read/write a raw key
 * and bypass the typed API.
 */
class DataStorePreferencesRepository(
    private val context: Context
) : PreferencesRepository {

    private object Keys {
        val editorFontSizeSp = intPreferencesKey("editor_font_size_sp")
        val tabWidthSpaces = intPreferencesKey("tab_width_spaces")
        val showLineNumbers = booleanPreferencesKey("show_line_numbers")
        val wordWrap = booleanPreferencesKey("word_wrap")
        val autoSave = booleanPreferencesKey("auto_save")
        val syntaxHighlighting = booleanPreferencesKey("syntax_highlighting")
        val buildVerbosity = stringPreferencesKey("build_verbosity")
        val darkTheme = booleanPreferencesKey("dark_theme")
        val firstRunCompleted = booleanPreferencesKey("first_run_completed")
        val projectsRootUri = stringPreferencesKey("projects_root_uri")
    }

    override fun observe(): Flow<AppPreferences> =
        context.appPreferencesDataStore.data.map { p ->
            AppPreferences(
                editorFontSizeSp = p[Keys.editorFontSizeSp] ?: 13,
                tabWidthSpaces = p[Keys.tabWidthSpaces] ?: 4,
                showLineNumbers = p[Keys.showLineNumbers] ?: true,
                wordWrap = p[Keys.wordWrap] ?: false,
                autoSave = p[Keys.autoSave] ?: true,
                syntaxHighlightingEnabled = p[Keys.syntaxHighlighting] ?: true,
                buildVerbosity = AppPreferences.BuildVerbosity
                    .valueOf(p[Keys.buildVerbosity] ?: AppPreferences.BuildVerbosity.NORMAL.name),
                darkTheme = p[Keys.darkTheme] ?: true,
                firstRunCompleted = p[Keys.firstRunCompleted] ?: false,
                projectsRootUri = p[Keys.projectsRootUri]
            )
        }

    override suspend fun update(transform: (AppPreferences) -> AppPreferences) {
        context.appPreferencesDataStore.edit { p ->
            val current = AppPreferences(
                editorFontSizeSp = p[Keys.editorFontSizeSp] ?: 13,
                tabWidthSpaces = p[Keys.tabWidthSpaces] ?: 4,
                showLineNumbers = p[Keys.showLineNumbers] ?: true,
                wordWrap = p[Keys.wordWrap] ?: false,
                autoSave = p[Keys.autoSave] ?: true,
                syntaxHighlightingEnabled = p[Keys.syntaxHighlighting] ?: true,
                buildVerbosity = AppPreferences.BuildVerbosity
                    .valueOf(p[Keys.buildVerbosity] ?: AppPreferences.BuildVerbosity.NORMAL.name),
                darkTheme = p[Keys.darkTheme] ?: true,
                firstRunCompleted = p[Keys.firstRunCompleted] ?: false,
                projectsRootUri = p[Keys.projectsRootUri]
            )
            val next = transform(current)
            p[Keys.editorFontSizeSp] = next.editorFontSizeSp
            p[Keys.tabWidthSpaces] = next.tabWidthSpaces
            p[Keys.showLineNumbers] = next.showLineNumbers
            p[Keys.wordWrap] = next.wordWrap
            p[Keys.autoSave] = next.autoSave
            p[Keys.syntaxHighlighting] = next.syntaxHighlightingEnabled
            p[Keys.buildVerbosity] = next.buildVerbosity.name
            p[Keys.darkTheme] = next.darkTheme
            p[Keys.firstRunCompleted] = next.firstRunCompleted
            if (next.projectsRootUri == null) p.remove(Keys.projectsRootUri)
            else p[Keys.projectsRootUri] = next.projectsRootUri
        }
    }

    override suspend fun setEditorFontSizeSp(size: Int) =
        update { it.copy(editorFontSizeSp = size.coerceIn(8, 32)) }

    override suspend fun setTabWidthSpaces(spaces: Int) =
        update { it.copy(tabWidthSpaces = spaces.coerceIn(2, 8)) }

    override suspend fun setShowLineNumbers(show: Boolean) =
        update { it.copy(showLineNumbers = show) }

    override suspend fun setWordWrap(wrap: Boolean) =
        update { it.copy(wordWrap = wrap) }

    override suspend fun setAutoSave(enabled: Boolean) =
        update { it.copy(autoSave = enabled) }

    override suspend fun setSyntaxHighlightingEnabled(enabled: Boolean) =
        update { it.copy(syntaxHighlightingEnabled = enabled) }

    override suspend fun setBuildVerbosity(verbosity: AppPreferences.BuildVerbosity) =
        update { it.copy(buildVerbosity = verbosity) }

    override suspend fun setDarkTheme(enabled: Boolean) =
        update { it.copy(darkTheme = enabled) }

    override suspend fun setFirstRunCompleted(completed: Boolean) =
        update { it.copy(firstRunCompleted = completed) }

    override suspend fun setProjectsRootUri(uri: String?) =
        update { it.copy(projectsRootUri = uri) }
}
