package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.purnoPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "purno_settings"
)

class RetentionPreferences(private val context: Context) {

    val maxMessageLimit: Flow<Int> = context.purnoPreferencesDataStore.data.map { prefs ->
        prefs[KEY_MAX_MESSAGE_LIMIT] ?: DEFAULT_MESSAGE_LIMIT
    }

    val isBatteryBannerDismissed: Flow<Boolean> = context.purnoPreferencesDataStore.data.map { prefs ->
        prefs[KEY_BATTERY_BANNER_DISMISSED] ?: false
    }

    suspend fun getMaxMessageLimitOnce(): Int {
        return context.purnoPreferencesDataStore.data.map { prefs ->
            prefs[KEY_MAX_MESSAGE_LIMIT] ?: DEFAULT_MESSAGE_LIMIT
        }.first()
    }

    suspend fun setMaxMessageLimit(limit: Int) {
        val normalized = limit.coerceIn(MIN_LIMIT, MAX_LIMIT)
        context.purnoPreferencesDataStore.edit { prefs ->
            prefs[KEY_MAX_MESSAGE_LIMIT] = normalized
        }
    }

    suspend fun setBatteryBannerDismissed(dismissed: Boolean) {
        context.purnoPreferencesDataStore.edit { prefs ->
            prefs[KEY_BATTERY_BANNER_DISMISSED] = dismissed
        }
    }

    companion object {
        const val DEFAULT_MESSAGE_LIMIT = 100
        const val MIN_LIMIT = 50
        const val MAX_LIMIT = 500
        val RETENTION_OPTIONS = listOf(50, 100, 200, 500)

        private val KEY_MAX_MESSAGE_LIMIT = intPreferencesKey("max_message_limit")
        private val KEY_BATTERY_BANNER_DISMISSED = booleanPreferencesKey("battery_banner_dismissed")
    }
}
