package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArmanOfflineUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app declares isolated calendar sync network permission and navigates all phase02 modules offline`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val requestedPermissions = pkgInfo.requestedPermissions?.toList().orEmpty()
        assertTrue(
            "Phase 02 requires INTERNET exclusively for Calendar Occasion Synchronization",
            requestedPermissions.contains(Manifest.permission.INTERNET)
        )
        assertTrue(
            "Phase 02 checks connectivity status before occasion synchronization",
            requestedPermissions.contains(Manifest.permission.ACCESS_NETWORK_STATE)
        )

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("metric_active_projects").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("metric_active_projects").assertIsDisplayed()
        composeRule.onNodeWithTag("metric_active_members").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("metric_content_items"))
        composeRule.onNodeWithTag("metric_content_items").assertIsDisplayed()

        // Navigate to Projects
        composeRule.onNodeWithTag("bottom_nav_projects").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("projects_search_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("projects_search_input").assertIsDisplayed()

        // Navigate to Content Production
        composeRule.onNodeWithTag("bottom_nav_content_production").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("content_search_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("content_search_input").assertIsDisplayed()

        // Navigate to Calendar Hub & switch tabs offline
        composeRule.onNodeWithTag("bottom_nav_calendar").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("calendar_tab_MASTER").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("calendar_tab_OCCASIONS").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("occasions_sync_now_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("occasions_sync_now_button").assertIsDisplayed()
        composeRule.onNodeWithTag("calendar_tab_CAMPAIGNS").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("add_campaign_fab").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to Team Members
        composeRule.onNodeWithTag("bottom_nav_members").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("members_search_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("members_search_input").assertIsDisplayed()

        // Navigate to Settings via TopAppBar and verify language toggle + backup controls + stage templates
        composeRule.onNodeWithTag("top_settings_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("language_persian_chip").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("language_persian_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("language_english_chip").performClick()
        composeRule.onNodeWithTag("language_persian_chip").performClick()

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("export_backup_button"))
        composeRule.onNodeWithTag("export_backup_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("restore_backup_button"))
        composeRule.onNodeWithTag("restore_backup_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_stage_templates_button"))
        composeRule.onNodeWithTag("settings_stage_templates_button").assertIsDisplayed()
    }
}
