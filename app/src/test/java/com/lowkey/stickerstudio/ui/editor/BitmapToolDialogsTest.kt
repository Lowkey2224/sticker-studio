package com.lowkey.stickerstudio.ui.editor

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BitmapToolDialogsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun cutoutSupportsUndoAndAppliesTransparentBitmap() {
        val source = bitmap(2, 2, IntArray(4) { Color.WHITE })
        var applied: ImageBitmap? = null
        composeRule.setContent {
            StickerStudioTheme {
                CutoutToolDialog(
                    bitmap = source,
                    onDismissRequest = {},
                    onApply = { applied = it }
                )
            }
        }

        composeRule.onNodeWithTag(CutoutImageTestTag).performTouchInput {
            down(Offset(1f, 1f))
            up()
        }
        composeRule.onNodeWithTag(CutoutUndoTestTag).assertIsEnabled().performClick()
        composeRule.onNodeWithTag(CutoutImageTestTag).performTouchInput {
            down(Offset(1f, 1f))
            up()
        }
        composeRule.onNodeWithTag(ApplyBitmapToolTestTag).performClick()

        assertEquals(Color.TRANSPARENT, applied?.asAndroidBitmap()?.getPixel(0, 0))
        assertEquals(Color.WHITE, source.asAndroidBitmap().getPixel(0, 0))
    }

    @Test
    fun cropOverlayDragUpdatesRectangle() {
        val crop = mutableStateOf(Rect(0f, 0f, 4f, 4f))
        composeRule.setContent {
            StickerStudioTheme {
                CropOverlay(
                    bitmapWidth = 4,
                    bitmapHeight = 4,
                    crop = crop.value,
                    onCropChange = { crop.value = it },
                    modifier = Modifier.size(200.dp)
                )
            }
        }

        composeRule.onNodeWithTag(CropOverlayTestTag).performTouchInput {
            down(bottomRight - Offset(1f, 1f))
            moveBy(Offset(-10f, -10f))
            advanceEventTime(20)
            moveBy(Offset(-30f, -30f))
            advanceEventTime(20)
            up()
        }

        assertNotEquals(Rect(0f, 0f, 4f, 4f), crop.value)
        assertTrue(crop.value.right < 4f)
        assertTrue(crop.value.bottom < 4f)
    }

    @Test
    fun viewModelToolsReplaceBaseBitmapAndUndoRestoresIt() {
        val source = bitmap(2, 2, IntArray(4) { Color.WHITE })
        val viewModel = EditorViewModel()
        viewModel.setBaseBitmap(source)
        composeRule.setContent {
            StickerStudioTheme {
                BaseBitmapTools(viewModel)
            }
        }

        composeRule.onNodeWithTag(CutoutToolTestTag).performClick()
        composeRule.onNodeWithTag(CutoutImageTestTag).performTouchInput {
            down(Offset(1f, 1f))
            up()
        }
        composeRule.onNodeWithTag(ApplyBitmapToolTestTag).performClick()

        assertEquals(
            Color.TRANSPARENT,
            viewModel.state.value.baseBitmap?.asAndroidBitmap()?.getPixel(0, 0)
        )
        assertTrue(viewModel.undo())
        assertEquals(source, viewModel.state.value.baseBitmap)
    }

    private fun bitmap(width: Int, height: Int, colors: IntArray): ImageBitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(colors, 0, width, 0, 0, width, height)
        return bitmap.asImageBitmap()
    }
}
