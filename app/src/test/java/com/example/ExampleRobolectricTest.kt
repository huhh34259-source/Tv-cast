package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches USB Cast TV`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("USB Cast TV", appName)
    }

    @Test
    fun `dashboard and navigation tabs render properly`() {
        composeTestRule.onNodeWithTag("start_stop_mirroring_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_mode_game").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_mode_privacy").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_remote_record").performClick()
        composeTestRule.onNodeWithTag("touchpad_surface").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_profiles").performClick()
        composeTestRule.onNodeWithTag("add_tv_profile_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_settings_guide").performClick()
        composeTestRule.onNodeWithTag("bitrate_slider").assertIsDisplayed()
    }
}
