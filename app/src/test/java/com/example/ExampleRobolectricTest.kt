package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app launches and navigates 4 PLAYit tabs, import sheet, vault, and settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue("Expected non-blank app_name", context.getString(R.string.app_name).isNotBlank())

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_music").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tools").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_me").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("me_vault_row").performClick()
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onRoot().performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("me_settings_row").performClick()
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_video").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_add_button").performClick()
        composeRule.waitForIdle()
    }
}
