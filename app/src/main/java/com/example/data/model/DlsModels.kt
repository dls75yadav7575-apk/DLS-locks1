package com.example.data.model

import androidx.compose.ui.graphics.ImageBitmap

enum class AppFilter {
    ALL,
    LOCKED,
    OPEN
}

enum class MainTab {
    DASHBOARD,
    SECURITY,
    SETTINGS
}

enum class SecurityEventType {
    LOCKED_APP_BLOCKED,
    APP_UNLOCKED,
    WRONG_PASSWORD,
    PASSWORD_CHANGED,
    PROTECTION_TOGGLED,
    APP_LOCK_CHANGED,
    SERVICE_ENABLED,
    PREFERENCES_RESET
}

data class SecurityEvent(
    val id: String,
    val type: SecurityEventType,
    val title: String,
    val detail: String,
    val timestampMillis: Long
)

data class InstalledAppItem(
    val label: String,
    val packageName: String,
    val versionName: String,
    val isSystemApp: Boolean,
    val iconBitmap: ImageBitmap?
)

data class LockPreferences(
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val isUsingDefaultPassword: Boolean = true,
    val lockedPackages: Set<String> = emptySet(),
    val isMasterProtectionEnabled: Boolean = true,
    val relockOnExit: Boolean = true,
    val relockOnScreenOff: Boolean = true,
    val vibrateOnError: Boolean = true,
    val protectSelfOnOpen: Boolean = false,
    val showSystemApps: Boolean = true,
    val totalBlockedAttempts: Int = 0,
    val totalSuccessfulUnlocks: Int = 0,
    val securityEvents: List<SecurityEvent> = emptyList(),
    val isLoaded: Boolean = false
)

sealed interface AppsLoadState {
    data object Loading : AppsLoadState
    data class Success(val apps: List<InstalledAppItem>) : AppsLoadState
    data class Error(val message: String) : AppsLoadState
}
