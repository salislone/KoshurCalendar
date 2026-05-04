package com.sa.kcalendar.util

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingDataStore by preferencesDataStore(name = "user_settings")

object KashmiriCalendarManager {
    private val KASHMIRI_ENABLED_KEY = booleanPreferencesKey("kashmiri_enabled")

    fun isKashmiriEnabled(context: Context): Flow<Boolean> {
        return context.settingDataStore.data.map { preferences ->
            preferences[KASHMIRI_ENABLED_KEY] ?: true
        }
    }

    suspend fun setKashmiriEnabled(context: Context, enabled: Boolean) {
        context.settingDataStore.edit { preferences ->
            preferences[KASHMIRI_ENABLED_KEY] = enabled
        }
    }
}
