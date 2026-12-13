package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AdminConfig
import com.example.domain.DEFAULT_TELEGRAM_URL
import com.example.domain.DEFAULT_UPDATE_FILE_PATH
import com.example.domain.DEFAULT_USERKEY_URL
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.configDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "keyvault_command_config"
)

class ConfigPreferencesStore(private val context: Context) {

    private object Keys {
        val USERKEY_URL = stringPreferencesKey("userkey_url")
        val UPDATE_FILE_PATH = stringPreferencesKey("update_file_path")
        val TELEGRAM_URL = stringPreferencesKey("telegram_channel_url")
        val ENCRYPTED_PAT = stringPreferencesKey("encrypted_pat")
        val DARK_THEME = booleanPreferencesKey("dark_console_theme")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_epoch_ms")
    }

    val configFlow: Flow<AdminConfig> = context.configDataStore.data.map { prefs ->
        val encryptedPat = prefs[Keys.ENCRYPTED_PAT].orEmpty()
        AdminConfig(
            userkeyUrl = prefs[Keys.USERKEY_URL] ?: DEFAULT_USERKEY_URL,
            updateFilePath = prefs[Keys.UPDATE_FILE_PATH] ?: DEFAULT_UPDATE_FILE_PATH,
            telegramChannelUrl = prefs[Keys.TELEGRAM_URL] ?: DEFAULT_TELEGRAM_URL,
            pat = SecureTokenCipher.decrypt(encryptedPat),
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            lastSyncEpochMs = prefs[Keys.LAST_SYNC_MS] ?: 0L
        )
    }

    suspend fun saveConfig(
        userkeyUrl: String,
        updateFilePath: String,
        telegramChannelUrl: String,
        pat: String
    ) {
        val encrypted = SecureTokenCipher.encrypt(pat.trim())
        context.configDataStore.edit { prefs ->
            prefs[Keys.USERKEY_URL] = userkeyUrl.trim().ifBlank { DEFAULT_USERKEY_URL }
            prefs[Keys.UPDATE_FILE_PATH] = updateFilePath.trim().ifBlank { DEFAULT_UPDATE_FILE_PATH }
            prefs[Keys.TELEGRAM_URL] = telegramChannelUrl.trim().ifBlank { DEFAULT_TELEGRAM_URL }
            prefs[Keys.ENCRYPTED_PAT] = encrypted
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.configDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun setLastSyncEpochMs(epochMs: Long) {
        context.configDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_MS] = epochMs
        }
    }
}
