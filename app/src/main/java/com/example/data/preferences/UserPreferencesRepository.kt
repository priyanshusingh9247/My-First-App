package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.TaskPriority
import com.example.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ai_todo_preferences"
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dailyFocusGoalMinutes: Int = 180,
    val defaultPriority: TaskPriority = TaskPriority.MEDIUM
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val DEFAULT_PRIORITY = intPreferencesKey("default_priority")
    }

    val preferencesFlow: Flow<UserPreferences> = context.userPrefsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
                dailyFocusGoalMinutes = (prefs[Keys.DAILY_GOAL_MINUTES] ?: 180).coerceIn(30, 600),
                defaultPriority = TaskPriority.fromLevel(prefs[Keys.DEFAULT_PRIORITY] ?: 2)
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun setDailyFocusGoalMinutes(minutes: Int) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.DAILY_GOAL_MINUTES] = minutes.coerceIn(30, 600)
        }
    }

    suspend fun setDefaultPriority(priority: TaskPriority) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_PRIORITY] = priority.level
        }
    }
}
