package com.fourdevs.scanvault.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "scanvault_prefs")

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val darkMode: Flow<Boolean> = preferenceFlow(DARK_MODE, false)
    val ocrLanguage: Flow<String> = preferenceFlow(OCR_LANGUAGE, "en")
    val cloudSync: Flow<Boolean> = preferenceFlow(CLOUD_SYNC, true)
    val notificationsEnabled: Flow<Boolean> = preferenceFlow(NOTIFICATIONS_ENABLED, true)
    val lastSyncTime: Flow<Long> = preferenceFlow(LAST_SYNC_TIME, 0L)

    suspend fun setDarkMode(enabled: Boolean) = writePref(DARK_MODE, enabled)
    suspend fun setOcrLanguage(language: String) = writePref(OCR_LANGUAGE, language)
    suspend fun setCloudSync(enabled: Boolean) = writePref(CLOUD_SYNC, enabled)
    suspend fun setNotificationsEnabled(enabled: Boolean) = writePref(NOTIFICATIONS_ENABLED, enabled)
    suspend fun setLastSyncTime(time: Long) = writePref(LAST_SYNC_TIME, time)

    private fun <T> preferenceFlow(key: Preferences.Key<T>, default: T): Flow<T> =
        context.dataStore.data
            .catch { emit(emptyPreferences()) }
            .map { it[key] ?: default }

    private suspend fun <T> writePref(key: Preferences.Key<T>, value: T) {
        context.dataStore.edit { prefs -> prefs[key] = value }
    }

    private companion object {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val OCR_LANGUAGE = stringPreferencesKey("ocr_language")
        val CLOUD_SYNC = booleanPreferencesKey("cloud_sync")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val LAST_SYNC_TIME = longPreferencesKey("last_sync_time")
    }
}
