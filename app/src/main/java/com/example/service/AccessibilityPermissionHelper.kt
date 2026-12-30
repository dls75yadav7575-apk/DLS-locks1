package com.example.service

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

/**
 * Checks real OS-level enabled state of DlsLockAccessibilityService and opens
 * the actual Android Accessibility Settings screen via Settings.ACTION_ACCESSIBILITY_SETTINGS.
 * Never simulates or spoofs Android permissions.
 */
object AccessibilityPermissionHelper {

    fun isServiceEnabled(context: Context): Boolean {
        val expectedComponent = ComponentName(context, DlsLockAccessibilityService::class.java)

        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val enabledList = manager?.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        )
        if (enabledList != null) {
            val matched = enabledList.any { info ->
                val serviceInfo = info.resolveInfo?.serviceInfo ?: return@any false
                serviceInfo.packageName == expectedComponent.packageName &&
                    serviceInfo.name == expectedComponent.className
            }
            if (matched) return true
        }

        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val expectedFlat = expectedComponent.flattenToString()
        val expectedShort = expectedComponent.flattenToShortString()
        return enabledServices.split(':')
            .any { entry ->
                entry.equals(expectedFlat, ignoreCase = true) ||
                    entry.equals(expectedShort, ignoreCase = true)
            }
    }

    /**
     * Launches Android Accessibility Settings directly using Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).
     * Returns true if the system settings activity was successfully started.
     */
    fun openAccessibilitySettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(fallback)
                true
            } catch (_: Exception) {
                false
            }
        } catch (_: SecurityException) {
            false
        }
    }
}
