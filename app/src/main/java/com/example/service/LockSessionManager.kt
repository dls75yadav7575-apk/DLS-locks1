package com.example.service

import android.os.SystemClock
import java.util.Collections

/**
 * Tracks temporarily unlocked app packages and prevents rapid re-trigger loops
 * when LockOverlayActivity finishes and returns focus to the unlocked app.
 */
object LockSessionManager {
    private const val LAUNCH_COOLDOWN_MS = 750L

    private val unlockedPackages: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())
    @Volatile
    var lastForegroundPackage: String? = null
        private set

    @Volatile
    private var lastLockLaunchTimeMs: Long = 0L

    @Volatile
    private var lastLockLaunchPkg: String? = null

    fun markUnlocked(packageName: String) {
        unlockedPackages.add(packageName)
        lastForegroundPackage = packageName
    }

    fun isTemporarilyUnlocked(packageName: String): Boolean =
        unlockedPackages.contains(packageName)

    fun revokeUnlock(packageName: String) {
        unlockedPackages.remove(packageName)
    }

    fun clearAllUnlocks() {
        unlockedPackages.clear()
        lastForegroundPackage = null
    }

    fun onForegroundPackageChanged(
        newPackage: String,
        relockOnExit: Boolean,
        ownPackage: String
    ) {
        val previous = lastForegroundPackage
        if (relockOnExit && previous != null && previous != newPackage && newPackage != ownPackage) {
            unlockedPackages.remove(previous)
        }
        if (newPackage != ownPackage) {
            lastForegroundPackage = newPackage
        }
    }

    fun shouldThrottleLaunch(packageName: String): Boolean {
        val now = SystemClock.elapsedRealtime()
        val samePkg = lastLockLaunchPkg == packageName
        return if (samePkg && (now - lastLockLaunchTimeMs) < LAUNCH_COOLDOWN_MS) {
            true
        } else {
            lastLockLaunchPkg = packageName
            lastLockLaunchTimeMs = now
            false
        }
    }
}
