package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import com.example.data.apps.InstalledAppsRepository
import com.example.data.local.LockPreferencesStore
import com.example.ui.lock.LockOverlayActivity

/**
 * Native Android AccessibilityService that monitors window-state package changes only
 * (canRetrieveWindowContent="false") and launches LockOverlayActivity whenever a locked
 * package enters the foreground.
 */
class DlsLockAccessibilityService : AccessibilityService() {

    private lateinit var preferencesStore: LockPreferencesStore
    private lateinit var appsRepository: InstalledAppsRepository
    private var defaultLauncherPackages: Set<String> = emptySet()
    private var inputMethodPackages: Set<String> = emptySet()

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                val prefs = preferencesStore.state.value
                if (prefs.relockOnScreenOff) {
                    LockSessionManager.clearAllUnlocks()
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        preferencesStore = LockPreferencesStore.getInstance(this)
        appsRepository = InstalledAppsRepository(this)
        refreshExemptPackages()
        registerScreenOffReceiver()
        isServiceConnectedLive = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkgName = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return

        val prefs = preferencesStore.state.value
        if (!prefs.isMasterProtectionEnabled) return

        // Ignore DLS Lock itself, system UI, active keyboards, and launchers
        if (pkgName == packageName || isSystemExemptPackage(pkgName)) {
            if (defaultLauncherPackages.contains(pkgName) && prefs.relockOnExit) {
                LockSessionManager.clearAllUnlocks()
            }
            return
        }

        LockSessionManager.onForegroundPackageChanged(
            newPackage = pkgName,
            relockOnExit = prefs.relockOnExit,
            ownPackage = packageName
        )

        if (!prefs.lockedPackages.contains(pkgName)) return
        if (LockSessionManager.isTemporarilyUnlocked(pkgName)) return
        if (LockSessionManager.shouldThrottleLaunch(pkgName)) return

        val label = appsRepository.getAppLabel(pkgName)
        preferencesStore.recordBlockedAttemptAsync(label, pkgName)

        val lockIntent = LockOverlayActivity.createIntent(
            context = this,
            lockedPackageName = pkgName,
            lockedAppLabel = label,
            isPreview = false
        ).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        startActivity(lockIntent)
    }

    override fun onInterrupt() {
        // No continuous feedback streams to interrupt.
    }

    override fun onDestroy() {
        super.onDestroy()
        isServiceConnectedLive = false
        try {
            unregisterReceiver(screenOffReceiver)
        } catch (_: IllegalArgumentException) {
            // Receiver was already unregistered.
        }
    }

    private fun registerScreenOffReceiver() {
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenOffReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(screenOffReceiver, filter)
        }
    }

    private fun refreshExemptPackages() {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val homeResolvers = packageManager.queryIntentActivities(homeIntent, 0)
        defaultLauncherPackages = homeResolvers.mapNotNull { it.activityInfo?.packageName }.toSet()

        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        inputMethodPackages = imm?.enabledInputMethodList?.mapNotNull { it.packageName }?.toSet()
            ?: emptySet()
    }

    private fun isSystemExemptPackage(pkg: String): Boolean {
        return pkg == "com.android.systemui" ||
            pkg == "android" ||
            defaultLauncherPackages.contains(pkg) ||
            inputMethodPackages.contains(pkg)
    }

    companion object {
        @Volatile
        var isServiceConnectedLive: Boolean = false
            private set
    }
}
