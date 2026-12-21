package com.lowkey.stickerstudio

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MainActivityRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesAndShowsTitle() {
        composeRule.onNodeWithText("Sticker Studio").assertExists()
    }

    @Test
    fun appLaunchesAndShowsDarkThemeHint() {
        composeRule.onNodeWithText("Dark Theme Test").assertExists()
    }
}
