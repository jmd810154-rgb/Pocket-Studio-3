package com.pocketapk.studio.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pocketapk.studio.LocalServices
import com.pocketapk.studio.core.preferences.AppPreferences
import com.pocketapk.studio.core.preferences.PreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    val state: StateFlow<AppPreferences?> = preferencesRepository.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setFontSize(sp: Int) = viewModelScope.launch { preferencesRepository.setEditorFontSizeSp(sp) }
    fun setTabWidth(sp: Int) = viewModelScope.launch { preferencesRepository.setTabWidthSpaces(sp) }
    fun setShowLineNumbers(b: Boolean) = viewModelScope.launch { preferencesRepository.setShowLineNumbers(b) }
    fun setWordWrap(b: Boolean) = viewModelScope.launch { preferencesRepository.setWordWrap(b) }
    fun setAutoSave(b: Boolean) = viewModelScope.launch { preferencesRepository.setAutoSave(b) }
    fun setSyntaxHighlighting(b: Boolean) = viewModelScope.launch { preferencesRepository.setSyntaxHighlightingEnabled(b) }
    fun setBuildVerbosity(v: AppPreferences.BuildVerbosity) = viewModelScope.launch { preferencesRepository.setBuildVerbosity(v) }
    fun setDarkTheme(b: Boolean) = viewModelScope.launch { preferencesRepository.setDarkTheme(b) }

    companion object {
        fun factory(preferencesRepository: PreferencesRepository) = viewModelFactory {
            initializer { SettingsViewModel(preferencesRepository) }
        }
    }
}
