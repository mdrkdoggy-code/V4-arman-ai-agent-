package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.armanSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "arman_agent_settings"
)

data class AppSettingsState(
    val language: AppLanguage = AppLanguage.FA,
    val lastBackupEpochMillis: Long? = null,
    val lastBackupFileName: String? = null,
    val lastOccasionSyncEpochMillis: Long? = null,
    val lastOccasionSyncYear: Int? = null,
    val lastOccasionSyncMessage: String? = null,
    val iranianFeedUrl: String = "",
    val internationalFeedUrl: String = "",
    val commercialFeedUrl: String = "",
    val defaultReminderOffsetMinutes: Int = 60,
    val preferExactAlarms: Boolean = true
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val LAST_BACKUP_FILE = stringPreferencesKey("last_backup_file")
        val LAST_OCCASION_SYNC_AT = longPreferencesKey("last_occasion_sync_at")
        val LAST_OCCASION_SYNC_YEAR = intPreferencesKey("last_occasion_sync_year")
        val LAST_OCCASION_SYNC_MESSAGE = stringPreferencesKey("last_occasion_sync_message")
        val IRANIAN_FEED_URL = stringPreferencesKey("iranian_occasion_feed_url")
        val INTERNATIONAL_FEED_URL = stringPreferencesKey("international_occasion_feed_url")
        val COMMERCIAL_FEED_URL = stringPreferencesKey("commercial_occasion_feed_url")
        val DEFAULT_REMINDER_OFFSET_MINUTES = intPreferencesKey("default_reminder_offset_minutes")
        val PREFER_EXACT_ALARMS = booleanPreferencesKey("prefer_exact_alarms")
    }

    val settingsFlow: Flow<AppSettingsState> = context.armanSettingsDataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.FA.code
        val lang = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.FA
        AppSettingsState(
            language = lang,
            lastBackupEpochMillis = prefs[Keys.LAST_BACKUP_AT],
            lastBackupFileName = prefs[Keys.LAST_BACKUP_FILE],
            lastOccasionSyncEpochMillis = prefs[Keys.LAST_OCCASION_SYNC_AT],
            lastOccasionSyncYear = prefs[Keys.LAST_OCCASION_SYNC_YEAR],
            lastOccasionSyncMessage = prefs[Keys.LAST_OCCASION_SYNC_MESSAGE],
            iranianFeedUrl = prefs[Keys.IRANIAN_FEED_URL].orEmpty(),
            internationalFeedUrl = prefs[Keys.INTERNATIONAL_FEED_URL].orEmpty(),
            commercialFeedUrl = prefs[Keys.COMMERCIAL_FEED_URL].orEmpty(),
            defaultReminderOffsetMinutes = prefs[Keys.DEFAULT_REMINDER_OFFSET_MINUTES] ?: 60,
            preferExactAlarms = prefs[Keys.PREFER_EXACT_ALARMS] ?: true
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.armanSettingsDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun recordBackupExport(fileName: String, timestamp: Long = System.currentTimeMillis()) {
        context.armanSettingsDataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_AT] = timestamp
            prefs[Keys.LAST_BACKUP_FILE] = fileName
        }
    }

    suspend fun recordOccasionSync(
        year: Int,
        timestamp: Long?,
        message: String
    ) {
        context.armanSettingsDataStore.edit { prefs ->
            if (timestamp != null) {
                prefs[Keys.LAST_OCCASION_SYNC_AT] = timestamp
            }
            prefs[Keys.LAST_OCCASION_SYNC_YEAR] = year
            prefs[Keys.LAST_OCCASION_SYNC_MESSAGE] = message
        }
    }

    suspend fun saveProviderFeedUrls(
        iranianFeedUrl: String,
        internationalFeedUrl: String,
        commercialFeedUrl: String
    ) {
        context.armanSettingsDataStore.edit { prefs ->
            prefs[Keys.IRANIAN_FEED_URL] = iranianFeedUrl.trim()
            prefs[Keys.INTERNATIONAL_FEED_URL] = internationalFeedUrl.trim()
            prefs[Keys.COMMERCIAL_FEED_URL] = commercialFeedUrl.trim()
        }
    }

    suspend fun updateNotificationSettings(
        defaultReminderOffsetMinutes: Int,
        preferExactAlarms: Boolean
    ) {
        context.armanSettingsDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_REMINDER_OFFSET_MINUTES] = defaultReminderOffsetMinutes.coerceAtLeast(1)
            prefs[Keys.PREFER_EXACT_ALARMS] = preferExactAlarms
        }
    }
}
