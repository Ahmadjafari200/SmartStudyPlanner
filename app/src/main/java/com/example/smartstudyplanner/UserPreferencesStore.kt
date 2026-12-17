package com.example.smartstudyplanner

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_study_settings")

data class AppSettingsState(
    val isDarkTheme: Boolean = true,
    val activeProfileId: Long = -1L,
    val dinnerHour: Int = 21,
    val studyStartHour: Int = 16,
    val breakMinutes: Int = 15,
    val sleepHour: Int = 22,
    val subjectColorsRaw: String = ""
) {
    fun toColorMap(): Map<String, Long> {
        if (subjectColorsRaw.isBlank()) return emptyMap()
        return subjectColorsRaw.split(";").mapNotNull { item ->
            val parts = item.split("=")
            if (parts.size == 2) {
                val hex = parts[1].toLongOrNull()
                if (hex != null) parts[0].trim() to hex else null
            } else null
        }.toMap()
    }
}

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
        val DINNER_HOUR = intPreferencesKey("dinner_hour")
        val STUDY_START_HOUR = intPreferencesKey("study_start_hour")
        val BREAK_MINUTES = intPreferencesKey("break_minutes")
        val SLEEP_HOUR = intPreferencesKey("sleep_hour")
        val SUBJECT_COLORS = stringPreferencesKey("subject_colors")
    }

    val settingsFlow: Flow<AppSettingsState> = context.dataStore.data.map { prefs ->
        AppSettingsState(
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: -1L,
            dinnerHour = prefs[Keys.DINNER_HOUR] ?: 21,
            studyStartHour = prefs[Keys.STUDY_START_HOUR] ?: 16,
            breakMinutes = prefs[Keys.BREAK_MINUTES] ?: 15,
            sleepHour = prefs[Keys.SLEEP_HOUR] ?: 22,
            subjectColorsRaw = prefs[Keys.SUBJECT_COLORS] ?: ""
        )
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = isDark }
    }

    suspend fun setActiveProfileId(profileId: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId }
    }

    suspend fun updateScheduleTimes(
        dinnerHour: Int,
        studyStartHour: Int,
        breakMinutes: Int,
        sleepHour: Int
    ) {
        context.dataStore.edit {
            it[Keys.DINNER_HOUR] = dinnerHour
            it[Keys.STUDY_START_HOUR] = studyStartHour
            it[Keys.BREAK_MINUTES] = breakMinutes
            it[Keys.SLEEP_HOUR] = sleepHour
        }
    }

    suspend fun setSubjectColor(subjectName: String, colorHex: Long) {
        context.dataStore.edit { prefs ->
            val currentMap = AppSettingsState(subjectColorsRaw = prefs[Keys.SUBJECT_COLORS] ?: "")
                .toColorMap()
                .toMutableMap()
            currentMap[subjectName.trim()] = colorHex
            prefs[Keys.SUBJECT_COLORS] = currentMap.entries.joinToString(";") { "${it.key}=${it.value}" }
        }
    }
}