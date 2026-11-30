package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.faceboteDataStore by preferencesDataStore(name = "facebote_prefs")

class ThemePreferences(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val starterFeedSeededKey = booleanPreferencesKey("starter_feed_seeded")
    private val starterVideosSeededKey = booleanPreferencesKey("starter_videos_seeded")

    val themeMode: Flow<ThemeMode> = context.faceboteDataStore.data.map { prefs ->
        val raw = prefs[themeModeKey]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.faceboteDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.name
        }
    }

    suspend fun isStarterFeedSeeded(): Boolean {
        return context.faceboteDataStore.data.map { prefs ->
            prefs[starterFeedSeededKey] ?: false
        }.first()
    }

    suspend fun markStarterFeedSeeded() {
        context.faceboteDataStore.edit { prefs ->
            prefs[starterFeedSeededKey] = true
        }
    }

    suspend fun isStarterVideosSeeded(): Boolean {
        return context.faceboteDataStore.data.map { prefs ->
            prefs[starterVideosSeededKey] ?: false
        }.first()
    }

    suspend fun markStarterVideosSeeded() {
        context.faceboteDataStore.edit { prefs ->
            prefs[starterVideosSeededKey] = true
        }
    }
}
