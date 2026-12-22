package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.color.DisplayType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.colorifyPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "colorify_prefs"
)

data class UserPreferences(
    val hasCompletedSetup: Boolean = false,
    val displayType: DisplayType = DisplayType.AMOLED,
    val isDarkMode: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val HAS_COMPLETED_SETUP = booleanPreferencesKey("has_completed_setup")
        val DISPLAY_TYPE = stringPreferencesKey("display_type")
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
    }

    val preferencesFlow: Flow<UserPreferences> = context.colorifyPrefsDataStore.data.map { prefs ->
        UserPreferences(
            hasCompletedSetup = prefs[Keys.HAS_COMPLETED_SETUP] ?: false,
            displayType = DisplayType.fromStoredName(prefs[Keys.DISPLAY_TYPE]),
            isDarkMode = prefs[Keys.IS_DARK_MODE] ?: false
        )
    }

    suspend fun completeSetup(displayType: DisplayType) {
        context.colorifyPrefsDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_SETUP] = true
            prefs[Keys.DISPLAY_TYPE] = displayType.name
        }
    }

    suspend fun setDisplayType(displayType: DisplayType) {
        context.colorifyPrefsDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_TYPE] = displayType.name
        }
    }

    suspend fun setDarkMode(isDark: Boolean) {
        context.colorifyPrefsDataStore.edit { prefs ->
            prefs[Keys.IS_DARK_MODE] = isDark
        }
    }
}
