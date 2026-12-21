package com.lowkey.stickerstudio.ui.navigation

import android.net.Uri
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun recentStickerOpensRealEditor() {
        lateinit var navController: NavHostController
        composeRule.setContent {
            navController = rememberNavController()
            StickerStudioTheme {
                StickerStudioApp(navController)
            }
        }

        composeRule.onNodeWithText("Telegram-Formate").performScrollTo()
        composeRule.onNodeWithText("Katze").performClick()
        composeRule.waitForIdle()

        assertEquals(EDITOR_ROUTE, navController.currentDestination?.route)
        assertEquals(
            "mock-cat",
            navController.currentBackStackEntry?.arguments?.getString("stickerId")
        )
        composeRule.onAllNodesWithText("Editor").assertCountEquals(1)
        composeRule.onAllNodesWithText("Export").assertCountEquals(1)
        composeRule.onAllNodesWithText("🅰️ Text").assertCountEquals(1)
    }

    @Test
    fun pickedImageRouteMapsUriAndIgnoresCancellation() {
        val uri = Uri.parse("content://image/1")

        assertEquals(editorRoute("content://image/1"), pickedImageRoute(uri))
        assertNull(pickedImageRoute(null))
    }


    @Test
    fun packDetailRouteEncodesPackId() {
        assertEquals("packs/pack%2F1", packDetailRoute("pack/1"))
    }

    @Test
    fun editorRouteEncodesStickerId() {
        assertEquals(
            "editor/content%3A%2F%2Fimage%2F1",
            editorRoute("content://image/1")
        )
    }
}
