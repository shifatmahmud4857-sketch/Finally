package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.util.CredentialCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bill_collect_prefs")

data class AppPrefsState(
    val languageCode: String = "bn",
    val username: String = AppConstants.DEFAULT_USERNAME,
    val passwordHash: String = AppPreferences.hashSecret(AppConstants.DEFAULT_PASSWORD),
    val pinHash: String = AppPreferences.hashSecret(AppConstants.DEFAULT_PIN),
    val isDefaultCredentials: Boolean = true,
    val isLoggedIn: Boolean = false,
    val isLocked: Boolean = false,
    val autoLockSeconds: Int = 300, // 5 minutes default
    val lastActiveEpochMillis: Long = 0L,
    val notificationsEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val rememberCredentials: Boolean = false,
    val savedUsername: String = "",
    val savedPassword: String = "",
    val patternHash: String = "",
    val patternEnabled: Boolean = false,
    val showPatternPath: Boolean = true
) {
    val hasPatternLock: Boolean
        get() = patternEnabled && patternHash.isNotEmpty()
}

class AppPreferences(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val USERNAME = stringPreferencesKey("username")
        val PASSWORD_HASH = stringPreferencesKey("password_hash")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val IS_DEFAULT_CREDENTIALS = booleanPreferencesKey("is_default_credentials")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val IS_LOCKED = booleanPreferencesKey("is_locked")
        val AUTO_LOCK_SECONDS = intPreferencesKey("auto_lock_seconds")
        val LAST_ACTIVE_MS = longPreferencesKey("last_active_epoch_millis")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val REMEMBER_CREDENTIALS = booleanPreferencesKey("remember_credentials")
        val SAVED_USERNAME = stringPreferencesKey("saved_username")
        val SAVED_PASSWORD_ENC = stringPreferencesKey("saved_password_enc")
        val PATTERN_HASH = stringPreferencesKey("pattern_hash")
        val PATTERN_ENABLED = booleanPreferencesKey("pattern_enabled")
        val SHOW_PATTERN_PATH = booleanPreferencesKey("show_pattern_path")
    }

    val state: Flow<AppPrefsState> = context.dataStore.data.map { prefs ->
        AppPrefsState(
            languageCode = prefs[Keys.LANGUAGE] ?: "bn",
            username = prefs[Keys.USERNAME] ?: AppConstants.DEFAULT_USERNAME,
            passwordHash = prefs[Keys.PASSWORD_HASH] ?: hashSecret(AppConstants.DEFAULT_PASSWORD),
            pinHash = prefs[Keys.PIN_HASH] ?: hashSecret(AppConstants.DEFAULT_PIN),
            isDefaultCredentials = prefs[Keys.IS_DEFAULT_CREDENTIALS] ?: true,
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            isLocked = prefs[Keys.IS_LOCKED] ?: false,
            autoLockSeconds = prefs[Keys.AUTO_LOCK_SECONDS] ?: 300,
            lastActiveEpochMillis = prefs[Keys.LAST_ACTIVE_MS] ?: 0L,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 9,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            rememberCredentials = prefs[Keys.REMEMBER_CREDENTIALS] ?: false,
            savedUsername = prefs[Keys.SAVED_USERNAME] ?: "",
            savedPassword = prefs[Keys.SAVED_PASSWORD_ENC]?.let { CredentialCipher.decrypt(it) } ?: "",
            patternHash = prefs[Keys.PATTERN_HASH] ?: "",
            patternEnabled = prefs[Keys.PATTERN_ENABLED] ?: false,
            showPatternPath = prefs[Keys.SHOW_PATTERN_PATH] ?: true
        )
    }

    suspend fun current(): AppPrefsState = state.first()

    suspend fun setLanguage(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setLoggedIn(loggedIn: Boolean) {
        context.dataStore.edit {
            it[Keys.IS_LOGGED_IN] = loggedIn
            it[Keys.IS_LOCKED] = false
            it[Keys.LAST_ACTIVE_MS] = System.currentTimeMillis()
        }
    }

    suspend fun setLocked(locked: Boolean) {
        context.dataStore.edit {
            it[Keys.IS_LOCKED] = locked
            if (!locked) it[Keys.LAST_ACTIVE_MS] = System.currentTimeMillis()
        }
    }

    suspend fun updateLastActive(now: Long = System.currentTimeMillis()) {
        context.dataStore.edit { it[Keys.LAST_ACTIVE_MS] = now }
    }

    suspend fun saveRememberedCredentials(remember: Boolean, username: String, password: String) {
        context.dataStore.edit {
            it[Keys.REMEMBER_CREDENTIALS] = remember
            if (remember) {
                it[Keys.SAVED_USERNAME] = username.trim()
                it[Keys.SAVED_PASSWORD_ENC] = CredentialCipher.encrypt(password)
            } else {
                it.remove(Keys.SAVED_USERNAME)
                it.remove(Keys.SAVED_PASSWORD_ENC)
            }
        }
    }

    suspend fun updatePassword(newUsername: String?, newPassword: String) {
        context.dataStore.edit {
            val finalUser = if (!newUsername.isNullOrBlank()) newUsername.trim() else it[Keys.USERNAME] ?: AppConstants.DEFAULT_USERNAME
            if (!newUsername.isNullOrBlank()) {
                it[Keys.USERNAME] = finalUser
            }
            it[Keys.PASSWORD_HASH] = hashSecret(newPassword)
            it[Keys.IS_DEFAULT_CREDENTIALS] = false
            if (it[Keys.REMEMBER_CREDENTIALS] == true) {
                it[Keys.SAVED_USERNAME] = finalUser
                it[Keys.SAVED_PASSWORD_ENC] = CredentialCipher.encrypt(newPassword)
            }
        }
    }

    suspend fun updatePin(newPin: String) {
        context.dataStore.edit {
            it[Keys.PIN_HASH] = hashSecret(newPin)
            it[Keys.IS_DEFAULT_CREDENTIALS] = false
        }
    }

    suspend fun updatePattern(newPattern: String) {
        context.dataStore.edit {
            it[Keys.PATTERN_HASH] = hashSecret(newPattern)
            it[Keys.PATTERN_ENABLED] = true
            it[Keys.IS_DEFAULT_CREDENTIALS] = false
        }
    }

    suspend fun setPatternEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.PATTERN_ENABLED] = enabled
        }
    }

    suspend fun setShowPatternPath(visible: Boolean) {
        context.dataStore.edit {
            it[Keys.SHOW_PATTERN_PATH] = visible
        }
    }

    suspend fun clearPattern() {
        context.dataStore.edit {
            it.remove(Keys.PATTERN_HASH)
            it[Keys.PATTERN_ENABLED] = false
        }
    }

    suspend fun setAutoLockSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.AUTO_LOCK_SECONDS] = seconds }
    }

    suspend fun setNotificationSettings(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.NOTIFICATIONS_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun verifyCredentials(username: String, password: String): Boolean {
        val current = current()
        return current.username.equals(username.trim(), ignoreCase = true) &&
            current.passwordHash == hashSecret(password)
    }

    suspend fun verifyPassword(password: String): Boolean {
        return current().passwordHash == hashSecret(password)
    }

    suspend fun verifyPin(pin: String): Boolean {
        return current().pinHash == hashSecret(pin)
    }

    suspend fun verifyPattern(pattern: String): Boolean {
        val current = current()
        return current.patternEnabled &&
            current.patternHash.isNotEmpty() &&
            current.patternHash == hashSecret(pattern)
    }

    suspend fun exportToJson(): JSONObject {
        val s = current()
        return JSONObject().apply {
            put("languageCode", s.languageCode)
            put("username", s.username)
            put("passwordHash", s.passwordHash)
            put("pinHash", s.pinHash)
            put("isDefaultCredentials", s.isDefaultCredentials)
            put("autoLockSeconds", s.autoLockSeconds)
            put("notificationsEnabled", s.notificationsEnabled)
            put("reminderHour", s.reminderHour)
            put("reminderMinute", s.reminderMinute)
            put("patternHash", s.patternHash)
            put("patternEnabled", s.patternEnabled)
            put("showPatternPath", s.showPatternPath)
        }
    }

    suspend fun importFromJson(obj: JSONObject) {
        context.dataStore.edit {
            if (obj.has("languageCode")) it[Keys.LANGUAGE] = obj.getString("languageCode")
            if (obj.has("username")) it[Keys.USERNAME] = obj.getString("username")
            if (obj.has("passwordHash")) it[Keys.PASSWORD_HASH] = obj.getString("passwordHash")
            if (obj.has("pinHash")) it[Keys.PIN_HASH] = obj.getString("pinHash")
            if (obj.has("isDefaultCredentials")) it[Keys.IS_DEFAULT_CREDENTIALS] = obj.getBoolean("isDefaultCredentials")
            if (obj.has("autoLockSeconds")) it[Keys.AUTO_LOCK_SECONDS] = obj.getInt("autoLockSeconds")
            if (obj.has("notificationsEnabled")) it[Keys.NOTIFICATIONS_ENABLED] = obj.getBoolean("notificationsEnabled")
            if (obj.has("reminderHour")) it[Keys.REMINDER_HOUR] = obj.getInt("reminderHour")
            if (obj.has("reminderMinute")) it[Keys.REMINDER_MINUTE] = obj.getInt("reminderMinute")
            if (obj.has("patternHash")) it[Keys.PATTERN_HASH] = obj.getString("patternHash")
            if (obj.has("patternEnabled")) it[Keys.PATTERN_ENABLED] = obj.getBoolean("patternEnabled")
            if (obj.has("showPatternPath")) it[Keys.SHOW_PATTERN_PATH] = obj.getBoolean("showPatternPath")
        }
    }

    companion object {
        private const val SALT = "BillCollect_ShifatMahmud_v1_"

        fun hashSecret(raw: String): String {
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest((SALT + raw).toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
