package com.lowkey.stickerstudio.ui.editor

import android.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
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
class DrawingToolTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun renderDrawingCreatesTransparentBitmapWithVisibleStroke() {
        val stroke = DrawStroke(
            points = listOf(Offset(0.1f, 0.5f), Offset(0.9f, 0.5f)),
            color = androidx.compose.ui.graphics.Color.Red,
            widthFraction = 0.1f
        )

        val bitmap = renderDrawing(100, 100, listOf(stroke)).asAndroidBitmap()

        assertEquals(Color.RED, bitmap.getPixel(50, 50))
        assertEquals(Color.TRANSPARENT, bitmap.getPixel(50, 10))
    }

    @Test
    fun dialogSupportsUndoClearAndApply() {
        var applied = false
        composeRule.setContent {
            StickerStudioTheme {
                DrawToolDialog(
                    bitmapWidth = 100,
                    bitmapHeight = 100,
                    onDismissRequest = {},
                    onApply = { applied = true }
                )
            }
        }

        composeRule.onNodeWithTag(ApplyDrawingTestTag).assertIsNotEnabled()
        composeRule.drawStroke()
        composeRule.onNodeWithTag(ApplyDrawingTestTag).assertIsEnabled()
        composeRule.onNodeWithTag(DrawingUndoTestTag)
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithTag(ApplyDrawingTestTag).assertIsNotEnabled()

        composeRule.drawStroke()
        composeRule.onNodeWithTag(DrawingClearTestTag)
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithTag(ApplyDrawingTestTag).assertIsNotEnabled()

        composeRule.drawStroke()
        composeRule.onNodeWithTag(ApplyDrawingTestTag).performClick()
        assertTrue(applied)
    }

    @Test
    fun viewModelToolAddsSelectedImageLayer() {
        val viewModel = EditorViewModel()
        composeRule.setContent {
            StickerStudioTheme {
                DrawTool(viewModel)
            }
        }

        composeRule.onNodeWithTag(DrawToolTestTag).performClick()
        composeRule.drawStroke()
        composeRule.onNodeWithTag(ApplyDrawingTestTag).performClick()

        val layer = viewModel.state.value.layers.single()
        assertTrue(layer.image is ImageSpec)
        assertEquals(layer.id, viewModel.state.value.selectedId)
        assertEquals(512, (layer.image as ImageSpec).bitmap.width)
    }

    private fun ComposeTestRule.drawStroke() {
        onNodeWithTag(DrawingCanvasTestTag).performTouchInput {
            down(Offset(20f, 20f))
            moveBy(Offset(60f, 40f))
            advanceEventTime(20)
            up()
        }
    }
}
