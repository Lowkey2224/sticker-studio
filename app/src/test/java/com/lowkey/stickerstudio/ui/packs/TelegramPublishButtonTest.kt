package com.lowkey.stickerstudio.ui.packs

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.lowkey.stickerstudio.data.Sticker
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TelegramPublishButtonTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyPackIsDisabledAndNonEmptyPackPublishes() {
        var published = false
        composeRule.setContent {
            StickerStudioTheme {
                TelegramPublishButton(
                    stickers = stickers(),
                    state = TelegramUploadUiState(),
                    onPublish = { published = true }
                )
            }
        }

        composeRule.onNodeWithTag(TelegramPublishTestTag).assertIsEnabled().performClick()
        assertTrue(published)
    }

    @Test
    fun emptyPackCannotPublish() {
        composeRule.setContent {
            StickerStudioTheme {
                TelegramPublishButton(
                    stickers = emptyList(),
                    state = TelegramUploadUiState()
                )
            }
        }
        composeRule.onNodeWithTag(TelegramPublishTestTag).assertIsNotEnabled()
    }

    @Test
    fun progressErrorAndSuccessLinkAreVisible() {
        composeRule.setContent {
            StickerStudioTheme {
                TelegramPublishButton(
                    stickers = stickers(),
                    state = TelegramUploadUiState(
                        inProgress = true,
                        completed = 1,
                        total = 2,
                        error = "Netzwerkfehler",
                        link = "https://t.me/addstickers/pack_by_test_bot"
                    )
                )
            }
        }

        composeRule.onNodeWithTag(TelegramPublishTestTag).assertIsNotEnabled()
        composeRule.onNodeWithTag(TelegramProgressTestTag).assertExists()
        composeRule.onNodeWithText("1 von 2 Sticker hochgeladen").assertExists()
        composeRule.onNodeWithTag(TelegramErrorTestTag).assertExists()
        composeRule.onNodeWithTag(TelegramLinkTestTag).assertExists()
        composeRule.onNodeWithTag(TelegramOpenLinkTestTag).assertExists()
    }

    private fun stickers() = listOf(
        Sticker("s1", "p1", "/tmp/s1.webp", "😀", 0),
        Sticker("s2", "p1", "/tmp/s2.webp", "🎉", 1)
    )
}
