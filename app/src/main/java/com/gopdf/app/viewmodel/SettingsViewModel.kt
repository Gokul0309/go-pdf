package com.gopdf.app.viewmodel

import android.app.Application
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

val Application.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val dataStore = application.dataStore

    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _isDarkModeSystem = MutableStateFlow(true)
    val isDarkModeSystem: StateFlow<Boolean> = _isDarkModeSystem.asStateFlow()

    companion object {
        private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        private val DARK_MODE_SYSTEM_KEY = booleanPreferencesKey("dark_mode_system")
    }

    init {
        viewModelScope.launch {
            dataStore.data.map { preferences ->
                preferences[DARK_MODE_SYSTEM_KEY] ?: true
            }.collect { isSystem ->
                _isDarkModeSystem.value = isSystem
            }
        }

        viewModelScope.launch {
            dataStore.data.map { preferences ->
                preferences[DARK_MODE_KEY] ?: false
            }.collect { isDark ->
                _isDarkMode.value = isDark
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.edit { preferences ->
                preferences[DARK_MODE_KEY] = enabled
                preferences[DARK_MODE_SYSTEM_KEY] = false
            }
            _isDarkModeSystem.value = false
        }
    }

    fun setDarkModeSystem(useSystem: Boolean) {
        viewModelScope.launch {
            dataStore.edit { preferences ->
                preferences[DARK_MODE_SYSTEM_KEY] = useSystem
            }
            _isDarkModeSystem.value = useSystem
        }
    }

    fun shouldUseDarkMode(): Boolean {
        return if (_isDarkModeSystem.value) {
            false // Will follow system
        } else {
            _isDarkMode.value
        }
    }
}
