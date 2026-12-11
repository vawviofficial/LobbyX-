package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class ThemeMode(
    val storageKey: String,
    val label: String,
    val subtitle: String
) {
    FREE_FIRE("free_fire", "Free Fire", "Booyah Blaze"),
    BGMI("bgmi", "BGMI", "Battleground Gold"),
    LIGHT("light", "Light", "Daytime Clean"),
    SOLAR_YELLOW("solar_yellow", "Solar Yellow", "Pure Yellow"),
    ELECTRIC_BLUE("electric_blue", "Electric Blue", "Pure Blue"),
    TURF_GREEN("turf_green", "Turf Green", "Pure Green"),
    BLAZE_ORANGE("blaze_orange", "Blaze Orange", "Pure Orange");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: FREE_FIRE
    }
}

private val Context.lobbyXThemeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lobbyx_theme_preferences"
)

class ThemePreferences(private val context: Context) {

    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val dontShowStartupNoticeKey = booleanPreferencesKey("dont_show_startup_notice")

    val themeModeFlow: Flow<ThemeMode> = context.applicationContext.lobbyXThemeDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            ThemeMode.fromKey(prefs[themeModeKey])
        }

    val dontShowStartupNoticeFlow: Flow<Boolean> = context.applicationContext.lobbyXThemeDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            prefs[dontShowStartupNoticeKey] ?: false
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.applicationContext.lobbyXThemeDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.storageKey
        }
    }

    suspend fun setDontShowStartupNotice(dontShow: Boolean) {
        context.applicationContext.lobbyXThemeDataStore.edit { prefs ->
            prefs[dontShowStartupNoticeKey] = dontShow
        }
    }
}
