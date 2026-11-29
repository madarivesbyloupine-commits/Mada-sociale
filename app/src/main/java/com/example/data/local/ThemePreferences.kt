package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.madaDataStore: DataStore<Preferences> by preferencesDataStore(name = "mada_social_prefs")

class ThemePreferences(private val context: Context) {
    companion object {
        private val DARK_THEME_KEY = booleanPreferencesKey("dark_theme_override")
        private val HAS_THEME_OVERRIDE_KEY = booleanPreferencesKey("has_theme_override")
        private val ACTIVE_USER_ID_KEY = stringPreferencesKey("active_user_id")
        private val ACTIVE_SESSION_ID_KEY = stringPreferencesKey("active_session_id")
    }

    val darkThemeOverrideFlow: Flow<Boolean?> = context.madaDataStore.data.map { prefs ->
        if (prefs[HAS_THEME_OVERRIDE_KEY] == true) {
            prefs[DARK_THEME_KEY] ?: false
        } else {
            null
        }
    }

    val activeUserIdFlow: Flow<String?> = context.madaDataStore.data.map { prefs ->
        prefs[ACTIVE_USER_ID_KEY]
    }

    val activeSessionIdFlow: Flow<String?> = context.madaDataStore.data.map { prefs ->
        prefs[ACTIVE_SESSION_ID_KEY]
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.madaDataStore.edit { prefs ->
            prefs[HAS_THEME_OVERRIDE_KEY] = true
            prefs[DARK_THEME_KEY] = isDark
        }
    }

    suspend fun setActiveSession(userId: String?, sessionId: String?) {
        context.madaDataStore.edit { prefs ->
            if (userId != null) prefs[ACTIVE_USER_ID_KEY] = userId else prefs.remove(ACTIVE_USER_ID_KEY)
            if (sessionId != null) prefs[ACTIVE_SESSION_ID_KEY] = sessionId else prefs.remove(ACTIVE_SESSION_ID_KEY)
        }
    }
}
