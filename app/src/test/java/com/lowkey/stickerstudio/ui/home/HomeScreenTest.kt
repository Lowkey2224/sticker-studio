package com.lowkey.stickerstudio.ui.home

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.lowkey.stickerstudio.data.StickerSpecs
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsHeaderCardsAndTelegramFormats() {
        composeRule.setContent {
            StickerStudioTheme {
                HomeScreen()
            }
        }

        composeRule.onAllNodesWithText("Sticker Studio").assertCountEquals(1)
        composeRule.onAllNodesWithText("Sticker erstellen").assertCountEquals(1)
        composeRule.onAllNodesWithText("Neues Stickerpaket").assertCountEquals(1)
        composeRule.onAllNodesWithText("Telegram-Formate").assertCountEquals(1)
        composeRule.onAllNodesWithText(
            "Statisch: PNG / WEBP · 512 px · max. 512 KB"
        ).assertCountEquals(1)
        composeRule.onAllNodesWithText(
            "Animiert: TGS · 512 px · max. 64 KB"
        ).assertCountEquals(1)
        composeRule.onAllNodesWithText(
            "Video: VP9 / WEBM · 512 px · max. 256 KB · max. 3 s"
        ).assertCountEquals(1)
    }

    @Test
    fun cardsInvokeClickCallbacks() {
        var createStickerClicks = 0
        var newPackClicks = 0
        composeRule.setContent {
            StickerStudioTheme {
                HomeScreen(
                    onCreateSticker = { createStickerClicks++ },
                    onNewPack = { newPackClicks++ }
                )
            }
        }

        composeRule.onNodeWithText("Sticker erstellen").performClick()
        composeRule.onNodeWithText("Neues Stickerpaket").performClick()

        assertEquals(1, createStickerClicks)
        assertEquals(1, newPackClicks)
    }

    @Test
    fun recentStickerClickInvokesCallback() {
        var clickedId: String? = null
        composeRule.setContent {
            StickerStudioTheme {
                HomeScreen(
                    recentStickers = listOf(
                        RecentSticker("mock-cat", "Katze", "🐱")
                    ),
                    onRecentStickerClick = { clickedId = it }
                )
            }
        }

        composeRule.onAllNodesWithText("Zuletzt bearbeitet").assertCountEquals(1)
        composeRule.onNodeWithText("Katze").performClick()

        assertEquals("mock-cat", clickedId)
    }

    @Test
    fun stickerSpecTextIncludesFormatsSizeAndDuration() {
        assertEquals(
            "Statisch: PNG / WEBP · 512 px · max. 512 KB",
            stickerSpecText("Statisch", StickerSpecs.STATIC)
        )
        assertEquals(
            "Video: VP9 / WEBM · 512 px · max. 256 KB · max. 3 s",
            stickerSpecText("Video", StickerSpecs.VIDEO)
        )
    }
}
