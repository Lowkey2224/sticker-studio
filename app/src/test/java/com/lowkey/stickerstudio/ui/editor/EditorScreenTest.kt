package com.lowkey.stickerstudio.ui.editor

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditorScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun screenWiresCanvasToolsBackAndUndoRedo() {
        val viewModel = EditorViewModel()
        viewModel.setBaseBitmap(
            Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
                .apply { eraseColor(Color.BLUE) }
                .asImageBitmap()
        )
        var back = false
        composeRule.setContent {
            StickerStudioTheme {
                EditorScreen(
                    viewModel = viewModel,
                    onBack = { back = true }
                )
            }
        }

        composeRule.onNodeWithText("Editor").assertExists()
        composeRule.onNodeWithTag(EditorCanvasTestTag).assertExists()
        composeRule.onNodeWithTag(CutoutToolTestTag).assertIsEnabled()
        composeRule.onNodeWithTag(CropToolTestTag).assertIsEnabled()
        composeRule.onNodeWithTag(TextToolTestTag).assertExists()
        composeRule.onNodeWithTag(EmojiToolTestTag).assertExists()
        composeRule.onNodeWithTag(DrawToolTestTag).assertExists()
        composeRule.onNodeWithTag(ExportToolTestTag).assertIsEnabled()
        composeRule.onNodeWithTag(EditorUndoTestTag).assertIsEnabled()
        composeRule.onNodeWithTag(EditorRedoTestTag).assertIsNotEnabled()

        composeRule.onNodeWithTag(EmojiToolTestTag)
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithTag(emojiOptionTestTag("🎉")).performClick()
        assertEquals(1, viewModel.state.value.layers.size)

        composeRule.onNodeWithTag(EditorUndoTestTag).performClick()
        assertTrue(viewModel.state.value.layers.isEmpty())
        composeRule.onNodeWithTag(EditorRedoTestTag).assertIsEnabled().performClick()
        assertEquals(1, viewModel.state.value.layers.size)

        composeRule.onNodeWithTag(EditorBackTestTag).performClick()
        assertTrue(back)
    }

    @Test
    fun bitmapToolsCanBeHiddenFromDuplicateLayerChips() {
        composeRule.setContent {
            StickerStudioTheme {
                EditorTools(
                    viewModel = EditorViewModel(),
                    showLayerChips = false
                )
            }
        }

        composeRule.onNodeWithTag(LayerChipsTestTag).assertDoesNotExist()
        composeRule.onNodeWithTag(TextToolTestTag).assertExists()
    }
}
