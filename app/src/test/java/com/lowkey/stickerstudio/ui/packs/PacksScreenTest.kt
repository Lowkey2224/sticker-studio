package com.lowkey.stickerstudio.ui.packs

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PacksScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsPackCardsWithCountsBadgesAndProgress() {
        val packs = listOf(
            packItem("p1", "Reisen", "✈️", stickerCount = 2, validCount = 2),
            packItem("p2", "Tiere", "🐼", stickerCount = 2, validCount = 1)
        )
        composeRule.setContent {
            StickerStudioTheme {
                PacksScreen(packs = packs)
            }
        }

        composeRule.onNodeWithText("Meine Pakete").assertExists()
        composeRule.onNodeWithText("Reisen").assertExists()
        composeRule.onNodeWithText("Tiere").assertExists()
        composeRule.onNodeWithText("✈️ · 2 Sticker").assertExists()
        composeRule.onNodeWithText("🐼 · 2 Sticker").assertExists()
        composeRule.onNodeWithText("✓ bereit").assertExists()
        composeRule.onNodeWithText("in Arbeit").assertExists()
        composeRule.onNodeWithContentDescription("Fortschritt: 100 %").assertExists()
        composeRule.onNodeWithContentDescription("Fortschritt: 50 %").assertExists()
    }

    @Test
    fun dialogValidatesInputAndCreatesPack() {
        var createdName: String? = null
        var createdEmoji: String? = null
        composeRule.setContent {
            StickerStudioTheme {
                PacksScreen(
                    packs = emptyList(),
                    onCreatePack = { name, emoji ->
                        createdName = name
                        createdEmoji = emoji
                    }
                )
            }
        }

        composeRule.onNodeWithText("➕").performClick()
        composeRule.onNodeWithText("Neues Stickerpaket").assertExists()
        composeRule.onNodeWithText("Erstellen").assertIsNotEnabled()

        composeRule.onNodeWithTag("packNameInput").performTextInput("  Mein Pack  ")
        composeRule.onNodeWithTag("packEmojiInput").performTextInput("  🎉  ")
        composeRule.onNodeWithText("Erstellen").assertIsEnabled()
        composeRule.onNodeWithText("Erstellen").performClick()

        assertEquals("Mein Pack", createdName)
        assertEquals("🎉", createdEmoji)
        composeRule.onNodeWithText("Neues Stickerpaket").assertDoesNotExist()
    }

    private fun packItem(
        id: String,
        name: String,
        emoji: String,
        stickerCount: Int,
        validCount: Int
    ) = PackListItem(
        pack = Pack(
            id = id,
            name = name,
            emoji = emoji,
            coverPath = null,
            createdAt = 1000L
        ),
        stickerCount = stickerCount,
        validStickerCount = validCount
    )
}
