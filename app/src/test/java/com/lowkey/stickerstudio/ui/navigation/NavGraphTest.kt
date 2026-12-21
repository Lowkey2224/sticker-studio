package com.lowkey.stickerstudio.ui.navigation

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NavGraphTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun bottomTabsNavigateBetweenScreens() {
        composeRule.setContent {
            StickerStudioTheme {
                StickerStudioApp()
            }
        }

        composeRule.onNodeWithText("Pakete").performClick()
        composeRule.onAllNodesWithText("Meine Pakete").assertCountEquals(1)

        composeRule.onNodeWithText("Einst.").performClick()
        composeRule.onAllNodesWithText("Einstellungen").assertCountEquals(1)

        composeRule.onNodeWithText("Start").performClick()
        composeRule.onAllNodesWithText("Sticker Studio").assertCountEquals(1)
    }

    @Test
    fun editorRouteEncodesStickerId() {
        assertEquals(
            "editor/content%3A%2F%2Fimage%2F1",
            editorRoute("content://image/1")
        )
    }
}
