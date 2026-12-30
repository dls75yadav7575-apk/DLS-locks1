package com.example

import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppFilter
import com.example.data.model.AppsLoadState
import com.example.data.model.InstalledAppItem
import com.example.data.model.LockPreferences
import com.example.service.AccessibilityPermissionHelper
import com.example.ui.DashboardUiState
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DlsLockTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DlsLockInteractionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleApps = listOf(
        InstalledAppItem("Calculator", "com.android.calculator2", "1.0", false, null),
        InstalledAppItem("Messages", "com.android.messaging", "2.1", false, null)
    )

    @Test
    fun dashboard_allButtonsSwitchesFiltersAndCardsAreInteractive() {
        var lockedPackages by mutableStateOf(emptySet<String>())
        var filter by mutableStateOf(AppFilter.ALL)
        var searchQuery by mutableStateOf("")
        var masterEnabled by mutableStateOf(true)
        var accessibilityClicks = 0
        var securityNavClicks = 0
        var longPressedPkg: String? = null

        composeRule.setContent {
            val filtered = sampleApps.filter { app ->
                val matchFilter = when (filter) {
                    AppFilter.ALL -> true
                    AppFilter.LOCKED -> lockedPackages.contains(app.packageName)
                    AppFilter.OPEN -> !lockedPackages.contains(app.packageName)
                }
                val matchQuery = searchQuery.isBlank() ||
                    app.label.lowercase().contains(searchQuery.lowercase())
                matchFilter && matchQuery
            }
            val uiState = DashboardUiState(
                appsState = AppsLoadState.Success(sampleApps),
                preferences = LockPreferences(
                    lockedPackages = lockedPackages,
                    isMasterProtectionEnabled = masterEnabled,
                    isUsingDefaultPassword = true,
                    isLoaded = true
                ),
                selectedFilter = filter,
                searchQuery = searchQuery,
                isAccessibilityEnabled = false,
                totalCount = sampleApps.size,
                lockedCount = lockedPackages.size,
                openCount = sampleApps.size - lockedPackages.size,
                filteredApps = filtered,
                hasUnlockedVisible = filtered.any { !lockedPackages.contains(it.packageName) },
                hasLockedVisible = filtered.any { lockedPackages.contains(it.packageName) }
            )

            DlsLockTheme {
                DashboardScreen(
                    uiState = uiState,
                    onSearchChange = { searchQuery = it },
                    onFilterChange = { filter = it },
                    onToggleAppLock = { app, lock ->
                        lockedPackages = if (lock) lockedPackages + app.packageName else lockedPackages - app.packageName
                    },
                    onToggleMasterProtection = { masterEnabled = it },
                    onOpenAccessibilitySettings = { accessibilityClicks++ },
                    onGoToSecurity = { securityNavClicks++ },
                    onOpenApp = { longPressedPkg = it },
                    onRefreshApps = {},
                    onLockAllVisible = {
                        lockedPackages = lockedPackages + filtered.map { it.packageName }
                    },
                    onUnlockAllVisible = {
                        lockedPackages = lockedPackages - filtered.map { it.packageName }.toSet()
                    }
                )
            }
        }

        // Accessibility warning card click
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("accessibility_warning_card"))
        composeRule.onNodeWithTag("accessibility_warning_card")
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, accessibilityClicks)

        // Default password banner click -> Security tab
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("default_password_banner"))
        composeRule.onNodeWithTag("default_password_banner").performClick()
        assertEquals(1, securityNavClicks)

        // Master protection switch
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("master_protection_switch"))
        composeRule.onNodeWithTag("master_protection_switch")
            .assertIsOn()
            .performClick()
            .assertIsOff()

        // Metric tiles switch filter
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("metric_locked_card"))
        composeRule.onNodeWithTag("metric_locked_card").performClick()
        assertEquals(AppFilter.LOCKED, filter)
        composeRule.onNodeWithTag("metric_open_card").performClick()
        assertEquals(AppFilter.OPEN, filter)
        composeRule.onNodeWithTag("metric_total_card").performClick()
        assertEquals(AppFilter.ALL, filter)

        // Search input + clear button
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("search_apps_input"))
        composeRule.onNodeWithTag("search_apps_input").performTextInput("Calc")
        assertEquals("Calc", searchQuery)
        composeRule.onNodeWithTag("clear_search_button").performClick()
        assertEquals("", searchQuery)

        // Individual app switch and combinedClickable row tap/long-press
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("app_row_com.android.calculator2"))
        composeRule.onNodeWithTag("lock_switch_com.android.calculator2")
            .assertIsOff()
            .performClick()
            .assertIsOn()
        assertTrue(lockedPackages.contains("com.android.calculator2"))

        composeRule.onNodeWithTag("app_row_com.android.calculator2")
            .performTouchInput { longClick() }
        assertEquals("com.android.calculator2", longPressedPkg)

        // Lock All & Unlock All buttons
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("lock_all_button"))
        composeRule.onNodeWithTag("lock_all_button")
            .assertIsEnabled()
            .performClick()
        assertEquals(2, lockedPackages.size)

        composeRule.onNodeWithTag("unlock_all_button")
            .assertIsEnabled()
            .performClick()
        assertEquals(0, lockedPackages.size)
    }

    @Test
    fun accessibilityHelper_firesActualSettingsIntent() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val started = AccessibilityPermissionHelper.openAccessibilitySettings(context)
        assertTrue("Expected Accessibility Settings intent to launch", started)
        val launched = shadowOf(context).nextStartedActivity
        assertEquals(Settings.ACTION_ACCESSIBILITY_SETTINGS, launched.action)
    }

    @Test
    fun security_switchesAndInputsAreInteractive() {
        var relockExit by mutableStateOf(true)
        var relockScreenOff by mutableStateOf(true)

        composeRule.setContent {
            val uiState = DashboardUiState(
                preferences = LockPreferences(
                    relockOnExit = relockExit,
                    relockOnScreenOff = relockScreenOff,
                    isLoaded = true
                )
            )
            DlsLockTheme {
                SecurityScreen(
                    uiState = uiState,
                    onChangePassword = { _, _, _ -> Result.success("Updated") },
                    onToggleRelockOnExit = { relockExit = it },
                    onToggleRelockOnScreenOff = { relockScreenOff = it },
                    onToggleVibrateOnError = {},
                    onToggleProtectSelf = {},
                    onClearActivityLog = {},
                    onNotify = {}
                )
            }
        }

        composeRule.onNodeWithTag("security_list")
            .performScrollToNode(hasTestTag("toggle_relock_exit"))
        composeRule.onNodeWithTag("toggle_relock_exit")
            .assertIsOn()
            .performClick()
            .assertIsOff()
        assertEquals(false, relockExit)
    }

    @Test
    fun settings_cardsAndSwitchesAreClickable() {
        var openSettingsClicks = 0
        var disclosureClicks = 0
        var previewClicks = 0
        var showSystemApps by mutableStateOf(true)

        composeRule.setContent {
            val uiState = DashboardUiState(
                preferences = LockPreferences(showSystemApps = showSystemApps, isLoaded = true),
                isAccessibilityEnabled = false
            )
            DlsLockTheme {
                SettingsScreen(
                    uiState = uiState,
                    onOpenAccessibilitySettings = { openSettingsClicks++ },
                    onShowDisclosure = { disclosureClicks++ },
                    onPreviewLockScreen = { previewClicks++ },
                    onToggleShowSystemApps = { showSystemApps = it },
                    onVerifyPassword = { true },
                    onResetPreferences = {}
                )
            }
        }

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_accessibility_button"))
        composeRule.onNodeWithTag("settings_accessibility_button").performClick()
        assertEquals(1, openSettingsClicks)

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("preview_lock_screen_button"))
        composeRule.onNodeWithTag("preview_lock_screen_button").performClick()
        assertEquals(1, previewClicks)

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("view_disclosure_button"))
        composeRule.onNodeWithTag("view_disclosure_button").performClick()
        assertEquals(1, disclosureClicks)

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_system_apps_card"))
        composeRule.onNodeWithTag("settings_system_apps_card").performClick()
        assertEquals(false, showSystemApps)
    }
}
