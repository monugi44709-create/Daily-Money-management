package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "home_money_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val familyName: String = "My Family",
    val budgetAlertsEnabled: Boolean = true,
    val billRemindersEnabled: Boolean = true,
    val dailySummaryEnabled: Boolean = true
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FAMILY_NAME = stringPreferencesKey("family_name")
        val BUDGET_ALERTS = booleanPreferencesKey("budget_alerts")
        val BILL_REMINDERS = booleanPreferencesKey("bill_reminders")
        val DAILY_SUMMARY = booleanPreferencesKey("daily_summary")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
        val mode = runCatching { ThemeMode.valueOf(modeName) }.getOrDefault(ThemeMode.LIGHT)
        UserPreferences(
            themeMode = mode,
            familyName = prefs[Keys.FAMILY_NAME] ?: "My Family",
            budgetAlertsEnabled = prefs[Keys.BUDGET_ALERTS] ?: true,
            billRemindersEnabled = prefs[Keys.BILL_REMINDERS] ?: true,
            dailySummaryEnabled = prefs[Keys.DAILY_SUMMARY] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setFamilyName(name: String) {
        context.dataStore.edit { it[Keys.FAMILY_NAME] = name.trim().ifEmpty { "My Family" } }
    }

    suspend fun setBudgetAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BUDGET_ALERTS] = enabled }
    }

    suspend fun setBillRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BILL_REMINDERS] = enabled }
    }

    suspend fun setDailySummaryEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_SUMMARY] = enabled }
    }
}
