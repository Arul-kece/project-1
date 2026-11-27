package com.example.data.local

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

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "arus_kas_preferences")

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val autoSplitEnabled: Boolean = true,
    val paydayDay: Int = 25,
    val sourceBankLabel: String = "BCA Payroll • 8821",
    val sourceAccountHolder: String = "Rekening Pribadi",
    val detectedSalaryBalance: Long = 0L,
    val syncMode: SheetsSyncMode = SheetsSyncMode.APPS_SCRIPT,
    val appsScriptUrl: String = "",
    val spreadsheetId: String = "",
    val oauthAccessToken: String = "",
    val realtimeBackupEnabled: Boolean = true,
    val lastSyncTimestamp: Long = 0L,
    val lastSyncStatusMessage: String = "Belum terhubung ke Google Sheets"
) {
    val isSheetsConfigured: Boolean
        get() = when (syncMode) {
            SheetsSyncMode.APPS_SCRIPT -> appsScriptUrl.isNotBlank()
            SheetsSyncMode.SHEETS_API_V4 -> spreadsheetId.isNotBlank() && oauthAccessToken.isNotBlank()
        }
}

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_SPLIT_ENABLED = booleanPreferencesKey("auto_split_enabled")
        val PAYDAY_DAY = intPreferencesKey("payday_day")
        val SOURCE_BANK_LABEL = stringPreferencesKey("source_bank_label")
        val SOURCE_ACCOUNT_HOLDER = stringPreferencesKey("source_account_holder")
        val DETECTED_SALARY_BALANCE = longPreferencesKey("detected_salary_balance")
        val SYNC_MODE = stringPreferencesKey("sync_mode")
        val APPS_SCRIPT_URL = stringPreferencesKey("apps_script_url")
        val SPREADSHEET_ID = stringPreferencesKey("spreadsheet_id")
        val OAUTH_ACCESS_TOKEN = stringPreferencesKey("oauth_access_token")
        val REALTIME_BACKUP_ENABLED = booleanPreferencesKey("realtime_backup_enabled")
        val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
        val LAST_SYNC_MESSAGE = stringPreferencesKey("last_sync_message")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            autoSplitEnabled = prefs[Keys.AUTO_SPLIT_ENABLED] ?: true,
            paydayDay = prefs[Keys.PAYDAY_DAY] ?: 25,
            sourceBankLabel = prefs[Keys.SOURCE_BANK_LABEL] ?: "BCA Payroll • 8821",
            sourceAccountHolder = prefs[Keys.SOURCE_ACCOUNT_HOLDER] ?: "Rekening Pribadi",
            detectedSalaryBalance = prefs[Keys.DETECTED_SALARY_BALANCE] ?: 0L,
            syncMode = prefs[Keys.SYNC_MODE]?.let { runCatching { SheetsSyncMode.valueOf(it) }.getOrNull() } ?: SheetsSyncMode.APPS_SCRIPT,
            appsScriptUrl = prefs[Keys.APPS_SCRIPT_URL] ?: "",
            spreadsheetId = prefs[Keys.SPREADSHEET_ID] ?: "",
            oauthAccessToken = prefs[Keys.OAUTH_ACCESS_TOKEN] ?: "",
            realtimeBackupEnabled = prefs[Keys.REALTIME_BACKUP_ENABLED] ?: true,
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TIMESTAMP] ?: 0L,
            lastSyncStatusMessage = prefs[Keys.LAST_SYNC_MESSAGE] ?: "Belum terhubung ke Google Sheets"
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAutoSplitEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SPLIT_ENABLED] = enabled }
    }

    suspend fun setPaydayDay(day: Int) {
        context.dataStore.edit { it[Keys.PAYDAY_DAY] = day.coerceIn(1, 31) }
    }

    suspend fun updateSourceAccount(bankLabel: String, holder: String, balance: Long) {
        context.dataStore.edit {
            it[Keys.SOURCE_BANK_LABEL] = bankLabel.trim().ifBlank { "BCA Payroll" }
            it[Keys.SOURCE_ACCOUNT_HOLDER] = holder.trim().ifBlank { "Rekening Pribadi" }
            it[Keys.DETECTED_SALARY_BALANCE] = balance.coerceAtLeast(0L)
        }
    }

    suspend fun setDetectedSalaryBalance(balance: Long) {
        context.dataStore.edit { it[Keys.DETECTED_SALARY_BALANCE] = balance.coerceAtLeast(0L) }
    }

    suspend fun updateSheetsConfig(
        mode: SheetsSyncMode,
        appsScriptUrl: String,
        spreadsheetId: String,
        oauthAccessToken: String,
        realtimeEnabled: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.SYNC_MODE] = mode.name
            it[Keys.APPS_SCRIPT_URL] = appsScriptUrl.trim()
            it[Keys.SPREADSHEET_ID] = spreadsheetId.trim()
            it[Keys.OAUTH_ACCESS_TOKEN] = oauthAccessToken.trim()
            it[Keys.REALTIME_BACKUP_ENABLED] = realtimeEnabled
        }
    }

    suspend fun updateSpreadsheetId(spreadsheetId: String) {
        context.dataStore.edit { it[Keys.SPREADSHEET_ID] = spreadsheetId.trim() }
    }

    suspend fun updateLastSync(timestamp: Long, message: String) {
        context.dataStore.edit {
            if (timestamp > 0L) it[Keys.LAST_SYNC_TIMESTAMP] = timestamp
            it[Keys.LAST_SYNC_MESSAGE] = message
        }
    }
}
