package com.lowkey.stickerstudio

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
        composeRule.onAllNodesWithText("Sticker Studio").assertCountEquals(1)
    }

    @Test
    fun appLaunchesAndShowsBottomNavigation() {
        composeRule.onAllNodesWithText("Start").assertCountEquals(1)
        composeRule.onAllNodesWithText("Pakete").assertCountEquals(1)
        composeRule.onAllNodesWithText("Einst.").assertCountEquals(1)
    }
}
