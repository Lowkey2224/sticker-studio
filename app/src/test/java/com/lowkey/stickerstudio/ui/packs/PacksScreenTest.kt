package com.lowkey.stickerstudio.ui.packs

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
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

        composeRule.onAllNodesWithText("Meine Pakete").assertCountEquals(1)
        composeRule.onAllNodesWithText("Reisen").assertCountEquals(1)
        composeRule.onAllNodesWithText("Tiere").assertCountEquals(1)
        composeRule.onAllNodesWithText("✈️ · 2 Sticker").assertCountEquals(1)
        composeRule.onAllNodesWithText("🐼 · 2 Sticker").assertCountEquals(1)
        composeRule.onAllNodesWithText("✓ bereit").assertCountEquals(1)
        composeRule.onAllNodesWithText("in Arbeit").assertCountEquals(1)
        composeRule.onAllNodesWithContentDescription(
            "Fortschritt: 100 %"
        ).assertCountEquals(1)
        composeRule.onAllNodesWithContentDescription(
            "Fortschritt: 50 %"
        ).assertCountEquals(1)
    }


    @Test
    fun packCardRequestsDetailNavigation() {
        var clickedId: String? = null
        composeRule.setContent {
            StickerStudioTheme {
                PacksScreen(
                    packs = listOf(packItem("p1", "Reisen", "✈️", 1, 1)),
                    onPackClick = { clickedId = it.id }
                )
            }
        }

        composeRule.onNodeWithText("Reisen").performClick()

        assertEquals("p1", clickedId)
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
        composeRule.onAllNodesWithText("Neues Stickerpaket").assertCountEquals(1)
        composeRule.onNodeWithText("Erstellen").assertIsNotEnabled()

        composeRule.onNodeWithTag("packNameInput").performTextInput("  Mein Pack  ")
        composeRule.onNodeWithTag("packEmojiInput").performTextInput("  🎉  ")
        composeRule.onNodeWithText("Erstellen").assertIsEnabled()
        composeRule.onNodeWithText("Erstellen").performClick()

        assertEquals("Mein Pack", createdName)
        assertEquals("🎉", createdEmoji)
        composeRule.onAllNodesWithText("Neues Stickerpaket").assertCountEquals(0)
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
