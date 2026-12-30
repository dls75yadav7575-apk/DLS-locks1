package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityInteractionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivity_launchesAndRespondsToAllTabsAndControls() {
        composeRule.waitForIdle()

        // Dashboard renders and master switch responds to rapid toggles
        composeRule.onNodeWithTag("dashboard_list").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("master_protection_switch"))
        composeRule.onNodeWithTag("master_protection_switch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("master_protection_switch").performClick()
        composeRule.waitForIdle()

        // Filter chips and search input respond cleanly inside real MainActivity
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("search_apps_input"))
        composeRule.onNodeWithTag("search_apps_input").performTextInput("Test")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("clear_search_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("filter_locked_chip"))
        composeRule.onNodeWithTag("filter_locked_chip").performClick()
        composeRule.onNodeWithTag("filter_open_chip").performClick()
        composeRule.onNodeWithTag("filter_all_chip").performClick()
        composeRule.waitForIdle()

        // Switch to Security tab and toggle setting switch
        composeRule.onNodeWithTag("nav_security_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("security_list").assertIsDisplayed()
        composeRule.onNodeWithTag("security_list")
            .performScrollToNode(hasTestTag("toggle_relock_exit"))
        composeRule.onNodeWithTag("toggle_relock_exit").performClick()
        composeRule.waitForIdle()

        // Switch to Settings tab (even while top Snackbar may be showing)
        composeRule.onNodeWithTag("nav_settings_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").assertIsDisplayed()

        // Toggle Show System Apps card
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_system_apps_card"))
        composeRule.onNodeWithTag("settings_system_apps_card").performClick()
        composeRule.waitForIdle()

        // Open disclosure dialog and dismiss it cleanly (verifies no stuck overlay)
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("view_disclosure_button"))
        composeRule.onNodeWithTag("view_disclosure_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("disclosure_cancel_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Switch back to Dashboard tab
        composeRule.onNodeWithTag("nav_dashboard_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_list").assertIsDisplayed()
    }
}
