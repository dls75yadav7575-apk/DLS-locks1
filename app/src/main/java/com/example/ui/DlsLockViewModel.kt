package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.apps.InstalledAppsRepository
import com.example.data.local.LockPreferencesStore
import com.example.data.model.AppFilter
import com.example.data.model.AppsLoadState
import com.example.data.model.InstalledAppItem
import com.example.data.model.LockPreferences
import com.example.data.model.MainTab
import com.example.service.AccessibilityPermissionHelper
import com.example.service.DlsLockAccessibilityService
import com.example.service.LockSessionManager
import com.example.ui.lock.LockOverlayActivity
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val appsState: AppsLoadState = AppsLoadState.Loading,
    val preferences: LockPreferences = LockPreferences(),
    val selectedTab: MainTab = MainTab.DASHBOARD,
    val selectedFilter: AppFilter = AppFilter.ALL,
    val searchQuery: String = "",
    val isAccessibilityEnabled: Boolean = false,
    val isServiceConnectedLive: Boolean = false,
    val showDisclosureDialog: Boolean = false,
    val isSelfGateUnlocked: Boolean = false,
    val totalCount: Int = 0,
    val lockedCount: Int = 0,
    val openCount: Int = 0,
    val filteredApps: List<InstalledAppItem> = emptyList(),
    val hasUnlockedVisible: Boolean = false,
    val hasLockedVisible: Boolean = false
)

private data class ServiceFlags(
    val isAccessibilityEnabled: Boolean,
    val isServiceConnectedLive: Boolean,
    val showDisclosureDialog: Boolean,
    val isSelfGateUnlocked: Boolean
)

private data class NavFilterState(
    val selectedTab: MainTab,
    val selectedFilter: AppFilter,
    val searchQuery: String
)

class DlsLockViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferencesStore = LockPreferencesStore.getInstance(appContext)
    private val appsRepository = InstalledAppsRepository(appContext)

    private val _appsState = MutableStateFlow<AppsLoadState>(AppsLoadState.Loading)
    private val _selectedTab = MutableStateFlow(MainTab.DASHBOARD)
    private val _selectedFilter = MutableStateFlow(AppFilter.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _isAccessibilityEnabled = MutableStateFlow(false)
    private val _isServiceConnectedLive = MutableStateFlow(false)
    private val _showDisclosureDialog = MutableStateFlow(false)
    private val _isSelfGateUnlocked = MutableStateFlow(false)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val serviceFlagsFlow = combine(
        _isAccessibilityEnabled,
        _isServiceConnectedLive,
        _showDisclosureDialog,
        _isSelfGateUnlocked
    ) { enabled, live, showDisclosure, selfUnlocked ->
        ServiceFlags(
            isAccessibilityEnabled = enabled,
            isServiceConnectedLive = live,
            showDisclosureDialog = showDisclosure,
            isSelfGateUnlocked = selfUnlocked
        )
    }

    private val navFilterFlow = combine(
        _selectedTab,
        _selectedFilter,
        _searchQuery
    ) { tab, filter, query ->
        NavFilterState(
            selectedTab = tab,
            selectedFilter = filter,
            searchQuery = query
        )
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        _appsState,
        preferencesStore.state,
        navFilterFlow,
        serviceFlagsFlow
    ) { appsState, prefs, nav, flags ->
        val allApps = when (appsState) {
            is AppsLoadState.Success -> appsState.apps.filter { prefs.showSystemApps || !it.isSystemApp }
            else -> emptyList()
        }
        val lockedSet = prefs.lockedPackages
        val lockedCount = allApps.count { lockedSet.contains(it.packageName) }
        val openCount = allApps.size - lockedCount

        val trimmedQuery = nav.searchQuery.trim().lowercase()
        val filtered = allApps.filter { app ->
            val matchesFilter = when (nav.selectedFilter) {
                AppFilter.ALL -> true
                AppFilter.LOCKED -> lockedSet.contains(app.packageName)
                AppFilter.OPEN -> !lockedSet.contains(app.packageName)
            }
            val matchesQuery = trimmedQuery.isEmpty() ||
                app.label.lowercase().contains(trimmedQuery) ||
                app.packageName.lowercase().contains(trimmedQuery)
            matchesFilter && matchesQuery
        }

        val hasLockedVisible = filtered.any { lockedSet.contains(it.packageName) }
        val hasUnlockedVisible = filtered.any { !lockedSet.contains(it.packageName) }

        DashboardUiState(
            appsState = appsState,
            preferences = prefs,
            selectedTab = nav.selectedTab,
            selectedFilter = nav.selectedFilter,
            searchQuery = nav.searchQuery,
            isAccessibilityEnabled = flags.isAccessibilityEnabled,
            isServiceConnectedLive = flags.isServiceConnectedLive,
            showDisclosureDialog = flags.showDisclosureDialog,
            isSelfGateUnlocked = flags.isSelfGateUnlocked,
            totalCount = allApps.size,
            lockedCount = lockedCount,
            openCount = openCount,
            filteredApps = filtered,
            hasUnlockedVisible = hasUnlockedVisible,
            hasLockedVisible = hasLockedVisible
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    init {
        refreshServiceStatus()
        refreshInstalledApps()
    }

    fun refreshServiceStatus() {
        _isAccessibilityEnabled.value = AccessibilityPermissionHelper.isServiceEnabled(appContext)
        _isServiceConnectedLive.value = DlsLockAccessibilityService.isServiceConnectedLive
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _appsState.value = AppsLoadState.Loading
            try {
                val apps = appsRepository.loadInstalledApps()
                _appsState.value = AppsLoadState.Success(apps)
            } catch (e: Exception) {
                _appsState.value = AppsLoadState.Error(
                    e.message ?: "Unable to read installed apps from PackageManager."
                )
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun selectFilter(filter: AppFilter) {
        _selectedFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun showMessage(message: String) {
        _messages.tryEmit(message)
    }

    /**
     * Opens the real Android Accessibility Settings screen directly via
     * Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS). Never simulates permission grants.
     */
    fun openAccessibilitySettings(context: Context) {
        val launched = AccessibilityPermissionHelper.openAccessibilitySettings(context)
        if (!launched) {
            _messages.tryEmit("Could not open Android Accessibility Settings on this device.")
        }
    }

    fun showPermissionDisclosure() {
        _showDisclosureDialog.value = true
    }

    fun dismissDisclosureDialog() {
        _showDisclosureDialog.value = false
    }

    fun acceptDisclosureAndOpenSettings(context: Context) {
        _showDisclosureDialog.value = false
        openAccessibilitySettings(context)
    }

    fun toggleAppLock(app: InstalledAppItem, lock: Boolean) {
        viewModelScope.launch {
            preferencesStore.setAppLocked(app.packageName, app.label, lock)
            if (lock) {
                LockSessionManager.revokeUnlock(app.packageName)
            }
        }
    }

    fun lockAllVisible() {
        val visiblePackages = uiState.value.filteredApps
            .map { it.packageName }
            .toSet()
        if (visiblePackages.isEmpty()) {
            _messages.tryEmit("No apps match the current filter.")
            return
        }
        viewModelScope.launch {
            preferencesStore.setMultipleAppsLocked(visiblePackages, lockAll = true)
            LockSessionManager.clearAllUnlocks()
            _messages.tryEmit("Locked ${visiblePackages.size} apps.")
        }
    }

    fun unlockAllVisible() {
        val visiblePackages = uiState.value.filteredApps
            .map { it.packageName }
            .toSet()
        if (visiblePackages.isEmpty()) {
            _messages.tryEmit("No apps match the current filter.")
            return
        }
        viewModelScope.launch {
            preferencesStore.setMultipleAppsLocked(visiblePackages, lockAll = false)
            _messages.tryEmit("Unlocked ${visiblePackages.size} apps.")
        }
    }

    fun setMasterProtectionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setMasterProtectionEnabled(enabled)
            if (enabled) {
                LockSessionManager.clearAllUnlocks()
            }
            _messages.tryEmit(if (enabled) "Protection armed." else "Protection paused.")
        }
    }

    fun setRelockOnExit(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setRelockOnExit(enabled) }
    }

    fun setRelockOnScreenOff(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setRelockOnScreenOff(enabled) }
    }

    fun setVibrateOnError(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setVibrateOnError(enabled) }
    }

    fun setProtectSelfOnOpen(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setProtectSelfOnOpen(enabled)
            if (enabled) {
                _isSelfGateUnlocked.value = true
            }
        }
    }

    fun setShowSystemApps(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setShowSystemApps(enabled) }
    }

    suspend fun verifyPassword(candidate: String): Boolean {
        return preferencesStore.verifyPassword(candidate)
    }

    fun unlockSelfGate() {
        _isSelfGateUnlocked.value = true
    }

    fun lockSelfGateIfNeeded() {
        if (uiState.value.preferences.protectSelfOnOpen) {
            _isSelfGateUnlocked.value = false
        }
    }

    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): Result<String> {
        if (currentPassword.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your current password."))
        }
        val verified = preferencesStore.verifyPassword(currentPassword)
        if (!verified) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        if (newPassword.length < 4) {
            return Result.failure(IllegalArgumentException("New password must be at least 4 characters."))
        }
        if (newPassword != confirmPassword) {
            return Result.failure(IllegalArgumentException("New passwords do not match."))
        }
        preferencesStore.changePassword(newPassword)
        return Result.success("Password updated and hashed locally.")
    }

    fun clearSecurityLog() {
        viewModelScope.launch {
            preferencesStore.clearSecurityLog()
            _messages.tryEmit("Activity log cleared.")
        }
    }

    fun resetAllPreferences() {
        viewModelScope.launch {
            preferencesStore.resetAllPreferences()
            LockSessionManager.clearAllUnlocks()
            _isSelfGateUnlocked.value = true
            _messages.tryEmit("Preferences reset. Default password is DLS TOOLS.")
        }
    }

    fun launchLockPreview(context: Context) {
        val sampleApp = (uiState.value.appsState as? AppsLoadState.Success)
            ?.apps
            ?.firstOrNull { uiState.value.preferences.lockedPackages.contains(it.packageName) }
            ?: (uiState.value.appsState as? AppsLoadState.Success)?.apps?.firstOrNull()

        val pkg = sampleApp?.packageName ?: appContext.packageName
        val label = sampleApp?.label ?: "DLS Lock Preview"
        val intent = LockOverlayActivity.createIntent(
            context = context,
            lockedPackageName = pkg,
            lockedAppLabel = label,
            isPreview = true
        )
        context.startActivity(intent)
    }

    fun launchTargetApp(context: Context, packageName: String) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
        } else {
            _messages.tryEmit("No launcher entry found for $packageName")
        }
    }
}
