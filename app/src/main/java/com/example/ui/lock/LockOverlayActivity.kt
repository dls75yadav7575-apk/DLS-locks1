package com.example.ui.lock

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.apps.InstalledAppsRepository
import com.example.data.local.LockPreferencesStore
import com.example.service.LockSessionManager
import com.example.ui.theme.DlsLockTheme
import kotlinx.coroutines.launch

/**
 * Real native lock activity displayed above any protected package when
 * DlsLockAccessibilityService detects it entering the foreground.
 */
class LockOverlayActivity : ComponentActivity() {

    private lateinit var preferencesStore: LockPreferencesStore
    private lateinit var appsRepository: InstalledAppsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        preferencesStore = LockPreferencesStore.getInstance(this)
        appsRepository = InstalledAppsRepository(this)

        val lockedPackage = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: packageName
        val lockedLabel = intent.getStringExtra(EXTRA_APP_LABEL)
            ?.takeIf { it.isNotBlank() }
            ?: appsRepository.getAppLabel(lockedPackage)
        val isPreview = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false)
        val appIcon = appsRepository.getAppIconBitmap(lockedPackage)

        setContent {
            DlsLockTheme {
                val prefs by preferencesStore.state.collectAsState()
                val scope = rememberCoroutineScope()
                var failedAttempts by remember { mutableIntStateOf(0) }
                var errorMessage by remember { mutableStateOf<String?>(null) }

                BackHandler {
                    if (isPreview) {
                        finish()
                    } else {
                        navigateHome()
                    }
                }

                LockOverlayScreen(
                    appLabel = lockedLabel,
                    packageName = lockedPackage,
                    appIcon = appIcon,
                    isUsingDefaultPassword = prefs.isUsingDefaultPassword,
                    isPreview = isPreview,
                    failedAttempts = failedAttempts,
                    errorMessage = errorMessage,
                    secondaryLabel = if (isPreview) {
                        stringResource(R.string.lock_preview_close)
                    } else {
                        stringResource(R.string.lock_back_home)
                    },
                    onUnlockSubmit = { candidate ->
                        scope.launch {
                            val ok = preferencesStore.verifyPassword(candidate)
                            if (ok) {
                                if (!isPreview) {
                                    LockSessionManager.markUnlocked(lockedPackage)
                                    preferencesStore.recordSuccessfulUnlock(lockedLabel, lockedPackage)
                                }
                                finish()
                            } else {
                                failedAttempts += 1
                                errorMessage = getString(R.string.lock_wrong_password)
                                if (prefs.vibrateOnError) {
                                    triggerErrorHaptic()
                                }
                                if (!isPreview) {
                                    preferencesStore.recordWrongPasswordAttempt(lockedLabel)
                                }
                            }
                        }
                    },
                    onSecondaryAction = {
                        if (isPreview) finish() else navigateHome()
                    }
                )
            }
        }
    }

    private fun navigateHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(homeIntent)
        finish()
    }

    private fun triggerErrorHaptic() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(180L)
            }
        } catch (_: Exception) {
            // Device may lack vibrator hardware.
        }
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_locked_package_name"
        const val EXTRA_APP_LABEL = "extra_locked_app_label"
        const val EXTRA_IS_PREVIEW = "extra_is_preview"

        fun createIntent(
            context: Context,
            lockedPackageName: String,
            lockedAppLabel: String,
            isPreview: Boolean
        ): Intent {
            return Intent(context, LockOverlayActivity::class.java).apply {
                putExtra(EXTRA_PACKAGE_NAME, lockedPackageName)
                putExtra(EXTRA_APP_LABEL, lockedAppLabel)
                putExtra(EXTRA_IS_PREVIEW, isPreview)
            }
        }
    }
}
