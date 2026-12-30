package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.LockPreferences
import com.example.data.model.SecurityEvent
import com.example.data.model.SecurityEventType
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.dlsLockDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dls_lock_preferences"
)

/**
 * Single source of truth for local DLS Lock preferences backed by Jetpack DataStore Preferences.
 * Maintains an immediate in-memory StateFlow mirror so the AccessibilityService can check
 * locked packages with zero main-thread disk blocking.
 */
class LockPreferencesStore private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(LockPreferences())
    val state: StateFlow<LockPreferences> = _state.asStateFlow()

    init {
        scope.launch {
            initializeIfNeeded()
            appContext.dlsLockDataStore.data.collect { prefs ->
                _state.value = mapToPreferences(prefs)
            }
        }
    }

    suspend fun ensureLoaded(): LockPreferences {
        if (_state.value.isLoaded) return _state.value
        initializeIfNeeded()
        val prefs = appContext.dlsLockDataStore.data.first()
        val mapped = mapToPreferences(prefs)
        _state.value = mapped
        return mapped
    }

    private suspend fun initializeIfNeeded() {
        appContext.dlsLockDataStore.edit { prefs ->
            val existingHash = prefs[KEY_PASSWORD_HASH]
            val existingSalt = prefs[KEY_PASSWORD_SALT]
            if (existingHash.isNullOrBlank() || existingSalt.isNullOrBlank()) {
                val defaultHashed = PasswordHasher.hashPassword(PasswordHasher.DEFAULT_PASSWORD)
                prefs[KEY_PASSWORD_HASH] = defaultHashed.hashBase64
                prefs[KEY_PASSWORD_SALT] = defaultHashed.saltBase64
                prefs[KEY_USING_DEFAULT_PASSWORD] = true
            }
            if (prefs[KEY_MASTER_ENABLED] == null) prefs[KEY_MASTER_ENABLED] = true
            if (prefs[KEY_RELOCK_ON_EXIT] == null) prefs[KEY_RELOCK_ON_EXIT] = true
            if (prefs[KEY_RELOCK_ON_SCREEN_OFF] == null) prefs[KEY_RELOCK_ON_SCREEN_OFF] = true
            if (prefs[KEY_VIBRATE_ON_ERROR] == null) prefs[KEY_VIBRATE_ON_ERROR] = true
            if (prefs[KEY_PROTECT_SELF] == null) prefs[KEY_PROTECT_SELF] = false
            if (prefs[KEY_SHOW_SYSTEM_APPS] == null) prefs[KEY_SHOW_SYSTEM_APPS] = true
        }
    }

    private fun mapToPreferences(prefs: Preferences): LockPreferences {
        return LockPreferences(
            passwordHash = prefs[KEY_PASSWORD_HASH].orEmpty(),
            passwordSalt = prefs[KEY_PASSWORD_SALT].orEmpty(),
            isUsingDefaultPassword = prefs[KEY_USING_DEFAULT_PASSWORD] ?: true,
            lockedPackages = prefs[KEY_LOCKED_PACKAGES] ?: emptySet(),
            isMasterProtectionEnabled = prefs[KEY_MASTER_ENABLED] ?: true,
            relockOnExit = prefs[KEY_RELOCK_ON_EXIT] ?: true,
            relockOnScreenOff = prefs[KEY_RELOCK_ON_SCREEN_OFF] ?: true,
            vibrateOnError = prefs[KEY_VIBRATE_ON_ERROR] ?: true,
            protectSelfOnOpen = prefs[KEY_PROTECT_SELF] ?: false,
            showSystemApps = prefs[KEY_SHOW_SYSTEM_APPS] ?: true,
            totalBlockedAttempts = prefs[KEY_BLOCKED_ATTEMPTS] ?: 0,
            totalSuccessfulUnlocks = prefs[KEY_SUCCESSFUL_UNLOCKS] ?: 0,
            securityEvents = decodeEvents(prefs[KEY_SECURITY_EVENTS].orEmpty()),
            isLoaded = true
        )
    }

    suspend fun verifyPassword(candidate: String): Boolean {
        val current = ensureLoaded()
        return PasswordHasher.verifyPassword(candidate, current.passwordHash, current.passwordSalt)
    }

    suspend fun setAppLocked(packageName: String, appLabel: String, locked: Boolean) {
        val saved = appContext.dlsLockDataStore.edit { prefs ->
            val updated = (prefs[KEY_LOCKED_PACKAGES] ?: emptySet()).toMutableSet()
            if (locked) {
                updated.add(packageName)
            } else {
                updated.remove(packageName)
            }
            prefs[KEY_LOCKED_PACKAGES] = updated
            appendEvent(
                prefs,
                SecurityEvent(
                    id = UUID.randomUUID().toString(),
                    type = SecurityEventType.APP_LOCK_CHANGED,
                    title = if (locked) "App locked" else "App unlocked",
                    detail = "$appLabel ($packageName)",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
        _state.value = mapToPreferences(saved)
    }

    suspend fun setMultipleAppsLocked(packages: Set<String>, lockAll: Boolean) {
        val saved = appContext.dlsLockDataStore.edit { prefs ->
            val updated = (prefs[KEY_LOCKED_PACKAGES] ?: emptySet()).toMutableSet()
            if (lockAll) {
                updated.addAll(packages)
            } else {
                updated.removeAll(packages)
            }
            prefs[KEY_LOCKED_PACKAGES] = updated
            appendEvent(
                prefs,
                SecurityEvent(
                    id = UUID.randomUUID().toString(),
                    type = SecurityEventType.APP_LOCK_CHANGED,
                    title = if (lockAll) "Locked ${packages.size} apps" else "Unlocked ${packages.size} apps",
                    detail = "Bulk app protection update",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
        _state.value = mapToPreferences(saved)
    }

    suspend fun changePassword(newPassword: String) {
        val hashed = PasswordHasher.hashPassword(newPassword)
        val isDefault = newPassword == PasswordHasher.DEFAULT_PASSWORD
        val saved = appContext.dlsLockDataStore.edit { prefs ->
            prefs[KEY_PASSWORD_HASH] = hashed.hashBase64
            prefs[KEY_PASSWORD_SALT] = hashed.saltBase64
            prefs[KEY_USING_DEFAULT_PASSWORD] = isDefault
            appendEvent(
                prefs,
                SecurityEvent(
                    id = UUID.randomUUID().toString(),
                    type = SecurityEventType.PASSWORD_CHANGED,
                    title = "Password updated",
                    detail = if (isDefault) "Restored default DLS TOOLS password" else "Saved new salted PBKDF2 hash",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
        _state.value = mapToPreferences(saved)
    }

    suspend fun setMasterProtectionEnabled(enabled: Boolean) {
        val saved = appContext.dlsLockDataStore.edit { prefs ->
            prefs[KEY_MASTER_ENABLED] = enabled
            appendEvent(
                prefs,
                SecurityEvent(
                    id = UUID.randomUUID().toString(),
                    type = SecurityEventType.PROTECTION_TOGGLED,
                    title = if (enabled) "Protection armed" else "Protection paused",
                    detail = "Master lock switch updated",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
        _state.value = mapToPreferences(saved)
    }

    suspend fun setRelockOnExit(enabled: Boolean) {
        val saved = appContext.dlsLockDataStore.edit { prefs -> prefs[KEY_RELOCK_ON_EXIT] = enabled }
        _state.value = mapToPreferences(saved)
    }

    suspend fun setRelockOnScreenOff(enabled: Boolean) {
        val saved = appContext.dlsLockDataStore.edit { prefs -> prefs[KEY_RELOCK_ON_SCREEN_OFF] = enabled }
        _state.value = mapToPreferences(saved)
    }

    suspend fun setVibrateOnError(enabled: Boolean) {
        val saved = appContext.dlsLockDataStore.edit { prefs -> prefs[KEY_VIBRATE_ON_ERROR] = enabled }
        _state.value = mapToPreferences(saved)
    }

    suspend fun setProtectSelfOnOpen(enabled: Boolean) {
        val saved = appContext.dlsLockDataStore.edit { prefs -> prefs[KEY_PROTECT_SELF] = enabled }
        _state.value = mapToPreferences(saved)
    }

    suspend fun setShowSystemApps(enabled: Boolean) {
        val saved = appContext.dlsLockDataStore.edit { prefs -> prefs[KEY_SHOW_SYSTEM_APPS] = enabled }
        _state.value = mapToPreferences(saved)
    }

    fun recordBlockedAttemptAsync(appLabel: String, packageName: String) {
        scope.launch {
            appContext.dlsLockDataStore.edit { prefs ->
                prefs[KEY_BLOCKED_ATTEMPTS] = (prefs[KEY_BLOCKED_ATTEMPTS] ?: 0) + 1
                appendEvent(
                    prefs,
                    SecurityEvent(
                        id = UUID.randomUUID().toString(),
                        type = SecurityEventType.LOCKED_APP_BLOCKED,
                        title = "Blocked launch",
                        detail = "$appLabel ($packageName)",
                        timestampMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun recordSuccessfulUnlock(appLabel: String, packageName: String) {
        appContext.dlsLockDataStore.edit { prefs ->
            prefs[KEY_SUCCESSFUL_UNLOCKS] = (prefs[KEY_SUCCESSFUL_UNLOCKS] ?: 0) + 1
            appendEvent(
                prefs,
                SecurityEvent(
                    id = UUID.randomUUID().toString(),
                    type = SecurityEventType.APP_UNLOCKED,
                    title = "Unlocked session",
                    detail = "$appLabel ($packageName)",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun recordWrongPasswordAttempt(appLabel: String) {
        appContext.dlsLockDataStore.edit { prefs ->
            prefs[KEY_BLOCKED_ATTEMPTS] = (prefs[KEY_BLOCKED_ATTEMPTS] ?: 0) + 1
            appendEvent(
                prefs,
                SecurityEvent(
                    id = UUID.randomUUID().toString(),
                    type = SecurityEventType.WRONG_PASSWORD,
                    title = "Wrong password",
                    detail = "Denied access to $appLabel",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun clearSecurityLog() {
        appContext.dlsLockDataStore.edit { prefs ->
            prefs[KEY_SECURITY_EVENTS] = "[]"
        }
    }

    suspend fun resetAllPreferences() {
        val defaultHashed = PasswordHasher.hashPassword(PasswordHasher.DEFAULT_PASSWORD)
        appContext.dlsLockDataStore.edit { prefs ->
            prefs.clear()
            prefs[KEY_PASSWORD_HASH] = defaultHashed.hashBase64
            prefs[KEY_PASSWORD_SALT] = defaultHashed.saltBase64
            prefs[KEY_USING_DEFAULT_PASSWORD] = true
            prefs[KEY_MASTER_ENABLED] = true
            prefs[KEY_RELOCK_ON_EXIT] = true
            prefs[KEY_RELOCK_ON_SCREEN_OFF] = true
            prefs[KEY_VIBRATE_ON_ERROR] = true
            prefs[KEY_PROTECT_SELF] = false
            prefs[KEY_SHOW_SYSTEM_APPS] = true
            appendEvent(
                prefs,
                SecurityEvent(
                    id = UUID.randomUUID().toString(),
                    type = SecurityEventType.PREFERENCES_RESET,
                    title = "Preferences reset",
                    detail = "Default password DLS TOOLS restored",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    private fun appendEvent(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        event: SecurityEvent
    ) {
        val current = decodeEvents(prefs[KEY_SECURITY_EVENTS].orEmpty()).toMutableList()
        current.add(0, event)
        val trimmed = current.take(MAX_LOG_ENTRIES)
        prefs[KEY_SECURITY_EVENTS] = encodeEvents(trimmed)
    }

    private fun encodeEvents(events: List<SecurityEvent>): String {
        val array = JSONArray()
        for (event in events) {
            val obj = JSONObject()
                .put("id", event.id)
                .put("type", event.type.name)
                .put("title", event.title)
                .put("detail", event.detail)
                .put("ts", event.timestampMillis)
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeEvents(raw: String): List<SecurityEvent> {
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val typeName = obj.optString("type")
                    val type = SecurityEventType.entries.find { it.name == typeName }
                        ?: SecurityEventType.LOCKED_APP_BLOCKED
                    add(
                        SecurityEvent(
                            id = obj.optString("id"),
                            type = type,
                            title = obj.optString("title"),
                            detail = obj.optString("detail"),
                            timestampMillis = obj.optLong("ts")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val MAX_LOG_ENTRIES = 30
        private val KEY_PASSWORD_HASH = stringPreferencesKey("password_hash")
        private val KEY_PASSWORD_SALT = stringPreferencesKey("password_salt")
        private val KEY_USING_DEFAULT_PASSWORD = booleanPreferencesKey("using_default_password")
        private val KEY_LOCKED_PACKAGES = stringSetPreferencesKey("locked_packages")
        private val KEY_MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        private val KEY_RELOCK_ON_EXIT = booleanPreferencesKey("relock_on_exit")
        private val KEY_RELOCK_ON_SCREEN_OFF = booleanPreferencesKey("relock_on_screen_off")
        private val KEY_VIBRATE_ON_ERROR = booleanPreferencesKey("vibrate_on_error")
        private val KEY_PROTECT_SELF = booleanPreferencesKey("protect_self_on_open")
        private val KEY_SHOW_SYSTEM_APPS = booleanPreferencesKey("show_system_apps")
        private val KEY_BLOCKED_ATTEMPTS = intPreferencesKey("blocked_attempts")
        private val KEY_SUCCESSFUL_UNLOCKS = intPreferencesKey("successful_unlocks")
        private val KEY_SECURITY_EVENTS = stringPreferencesKey("security_events")

        @Volatile
        private var instance: LockPreferencesStore? = null

        fun getInstance(context: Context): LockPreferencesStore {
            return instance ?: synchronized(this) {
                instance ?: LockPreferencesStore(context.applicationContext).also { instance = it }
            }
        }
    }
}
