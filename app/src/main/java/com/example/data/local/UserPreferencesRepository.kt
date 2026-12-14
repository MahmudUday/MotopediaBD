package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "motopedia_prefs")

enum class AppThemeMode(val code: String) {
  SYSTEM("system"), LIGHT("light"), DARK("dark");

  companion object {
    fun fromCode(code: String?): AppThemeMode = entries.firstOrNull { it.code == code } ?: SYSTEM
  }
}

enum class AppLanguage(val code: String) {
  EN("en"),
  BN("bn");

  companion object {
    fun fromCode(code: String?): AppLanguage = if (code == "bn") BN else EN
  }
}

data class UserSettings(
  val language: AppLanguage = AppLanguage.EN,
  val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
  val notificationsEnabled: Boolean = true,
  val lastSyncEpochMs: Long = 0L,
  val lastSyncStatus: String = "seed_local",
)

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val LANGUAGE = stringPreferencesKey("app_language")
    val THEME_MODE = stringPreferencesKey("app_theme_mode")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
    val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
    val DEVICE_ID = stringPreferencesKey("anon_device_id")
  }

  val settingsFlow: Flow<UserSettings> =
    context.dataStore.data.map { prefs ->
      UserSettings(
        language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
        themeMode = AppThemeMode.fromCode(prefs[Keys.THEME_MODE]),
        notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
        lastSyncEpochMs = prefs[Keys.LAST_SYNC_MS] ?: 0L,
        lastSyncStatus = prefs[Keys.LAST_SYNC_STATUS] ?: "seed_local",
      )
    }

  suspend fun setThemeMode(mode: AppThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.code }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun updateSyncMeta(epochMs: Long, status: String) {
    context.dataStore.edit {
      it[Keys.LAST_SYNC_MS] = epochMs
      it[Keys.LAST_SYNC_STATUS] = status
    }
  }

  suspend fun getOrCreateDeviceId(): String {
    val current = context.dataStore.data.first()[Keys.DEVICE_ID]
    if (!current.isNullOrBlank()) return current
    val generated = UUID.randomUUID().toString()
    context.dataStore.edit { it[Keys.DEVICE_ID] = generated }
    return generated
  }
}
