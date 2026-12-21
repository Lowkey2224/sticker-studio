package com.lowkey.stickerstudio.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EditorToolsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun textToolCreatesConfiguredTextSpec() {
        var added: TextSpec? = null
        composeRule.setContent {
            StickerStudioTheme {
                EditorTools(
                    layers = emptyList(),
                    selectedId = null,
                    onSelectLayer = {},
                    onAddText = { added = it },
                    onAddEmoji = {}
                )
            }
        }

        composeRule.onNodeWithTag(TextToolTestTag).performClick()
        composeRule.onNodeWithTag(TextContentInputTestTag).performTextInput("Hallo")
        composeRule.onNodeWithText("Rot").performClick()
        composeRule.onNodeWithTag(TextSizeSliderTestTag).performSemanticsAction(
            SemanticsActions.SetProgress
        ) { it(48f) }
        composeRule.onNodeWithTag(ConfirmTextLayerTestTag).performClick()

        assertEquals(
            TextSpec(text = "Hallo", fontSizeSp = 48f, color = Color(0xFFE06666)),
            added
        )
        composeRule.onAllNodesWithText("Text hinzufügen").assertCountEquals(0)
    }

    @Test
    fun blankTextCannotBeConfirmed() {
        composeRule.setContent {
            StickerStudioTheme {
                TextLayerDialog(onDismissRequest = {}, onConfirm = {})
            }
        }

        composeRule.onNodeWithTag(ConfirmTextLayerTestTag).assertIsNotEnabled()
        composeRule.onNodeWithTag(TextContentInputTestTag).performTextInput("   ")
        composeRule.onNodeWithTag(ConfirmTextLayerTestTag).assertIsNotEnabled()
    }

    @Test
    fun emojiPickerReturnsSelectedEmojiAndCloses() {
        var added: String? = null
        composeRule.setContent {
            StickerStudioTheme {
                EditorTools(
                    layers = emptyList(),
                    selectedId = null,
                    onSelectLayer = {},
                    onAddText = {},
                    onAddEmoji = { added = it }
                )
            }
        }

        composeRule.onNodeWithTag(EmojiToolTestTag).performClick()
        composeRule.onAllNodesWithTag(EmojiPickerGridTestTag).assertCountEquals(1)
        composeRule.onNodeWithTag(emojiOptionTestTag("🎉")).performClick()

        assertEquals("🎉", added)
        composeRule.onAllNodesWithText("Emoji auswählen").assertCountEquals(0)
    }

    @Test
    fun viewModelToolsAddLayerAndSynchronizeChips() {
        val viewModel = EditorViewModel()
        composeRule.setContent {
            StickerStudioTheme {
                EditorTools(viewModel)
            }
        }

        composeRule.onNodeWithTag(EmojiToolTestTag).performClick()
        composeRule.onNodeWithTag(emojiOptionTestTag("😀")).performClick()
        composeRule.waitForIdle()

        val layer = viewModel.state.value.layers.single()
        assertEquals(EmojiSpec("😀"), layer.image)
        assertEquals(layer.id, viewModel.state.value.selectedId)
        composeRule.onNodeWithTag(layerChipTestTag(layer.id)).assertIsSelected()
    }

    @Test
    fun layerChipsMirrorLayersAndSelection() {
        val layers = listOf(
            StickerLayer("text", TextSpec("Hallo")),
            StickerLayer("emoji", EmojiSpec("🎉"))
        )
        var selectedId: String? = "text"
        composeRule.setContent {
            StickerStudioTheme {
                EditorLayerChips(
                    layers = layers,
                    selectedId = selectedId,
                    onSelectLayer = { selectedId = it }
                )
            }
        }

        composeRule.onNodeWithTag(layerChipTestTag("text")).assertIsSelected()
        composeRule.onNodeWithTag(layerChipTestTag("emoji")).assertIsNotSelected()
        composeRule.onNodeWithTag(layerChipTestTag("emoji")).performClick()

        assertEquals("emoji", selectedId)
        assertEquals("🅰️ Hallo", layerChipLabel(layers[0]))
        assertEquals("🎉", layerChipLabel(layers[1]))
    }

    @Test
    fun dismissingTextDialogDoesNotAddLayer() {
        var added: TextSpec? = null
        var dismissed = false
        composeRule.setContent {
            StickerStudioTheme {
                TextLayerDialog(
                    onDismissRequest = { dismissed = true },
                    onConfirm = { added = it }
                )
            }
        }

        composeRule.onNodeWithText("Abbrechen").performClick()

        assertTrue(dismissed)
        assertNull(added)
    }
}
