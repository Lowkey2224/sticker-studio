package com.lowkey.stickerstudio.ui.packs

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.data.Sticker
import com.lowkey.stickerstudio.ui.editor.emojiOptionTestTag
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PackDetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun gridOpensFullscreenPreviewAndBack() {
        var back = false
        composeRule.setContent {
            StickerStudioTheme {
                PackDetailScreen(
                    pack = pack(),
                    stickers = stickers(),
                    onBack = { back = true }
                )
            }
        }

        composeRule.onAllNodesWithTag(PackGridTestTag).assertCountEquals(1)
        composeRule.onAllNodesWithTag(ExportInstructionsTestTag).assertCountEquals(1)
        composeRule.onNodeWithTag(stickerTileTestTag("s1"))
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onAllNodesWithContentDescription("Vollbild s1").assertCountEquals(1)
        composeRule.onNodeWithTag(PreviewCloseTestTag).performClick()
        composeRule.onAllNodesWithContentDescription("Vollbild s1").assertCountEquals(0)
        composeRule.onNodeWithTag(PackBackTestTag).performClick()

        assertTrue(back)
    }

    @Test
    fun tileEmojiPickerReturnsStickerAndEmoji() {
        var changed: Pair<String, String>? = null
        composeRule.setContent {
            StickerStudioTheme {
                PackDetailScreen(
                    pack = pack(),
                    stickers = stickers(),
                    onBack = {},
                    onEmojiChange = { sticker, emoji -> changed = sticker.id to emoji }
                )
            }
        }

        composeRule.onNodeWithTag(stickerEmojiTestTag("s1")).performClick()
        composeRule.onNodeWithTag(emojiOptionTestTag("🎉")).performClick()

        assertEquals("s1" to "🎉", changed)
    }

    @Test
    fun longPressShowsMoveAndDeleteActions() {
        var moved: Pair<String, Int>? = null
        var deleted: String? = null
        composeRule.setContent {
            StickerStudioTheme {
                PackDetailScreen(
                    pack = pack(),
                    stickers = stickers(),
                    onBack = {},
                    onMove = { sticker, direction -> moved = sticker.id to direction },
                    onDelete = { deleted = it.id }
                )
            }
        }

        composeRule.onNodeWithTag(stickerTileTestTag("s1"))
            .performSemanticsAction(SemanticsActions.OnLongClick)
        composeRule.onNodeWithTag(StickerMoveLeftTestTag).assertIsNotEnabled()
        composeRule.onNodeWithTag(StickerMoveRightTestTag).performClick()
        assertEquals("s1" to 1, moved)

        composeRule.onNodeWithTag(stickerTileTestTag("s1"))
            .performSemanticsAction(SemanticsActions.OnLongClick)
        composeRule.onNodeWithTag(StickerDeleteTestTag).performClick()
        assertEquals("s1", deleted)
    }

    @Test
    fun telegramButtonUsesPackDetailCallback() {
        var published = false
        composeRule.setContent {
            StickerStudioTheme {
                PackDetailScreen(
                    pack = pack(),
                    stickers = stickers(),
                    onBack = {},
                    onTelegramPublish = { published = true }
                )
            }
        }

        composeRule.onNodeWithTag(TelegramPublishTestTag).performClick()
        assertTrue(published)
    }

    private fun pack() = Pack(
        id = "p1",
        name = "Reisen",
        emoji = "✈️",
        coverPath = null,
        createdAt = 1000L
    )

    private fun stickers() = listOf(
        Sticker("s1", "p1", "/tmp/s1.webp", "😀", 0),
        Sticker("s2", "p1", "/tmp/s2.webp", "🎉", 1)
    )
}
