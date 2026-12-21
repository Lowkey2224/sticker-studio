package com.lowkey.stickerstudio.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditorCanvasTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsViewScaleBadgeAndTogglesGrid() {
        val state = EditorState(
            layers = listOf(
                StickerLayer(
                    id = "image",
                    image = ImageSpec(ImageBitmap(2, 2)),
                    offset = Offset(10f, 20f),
                    scale = 1.2f,
                    rotation = 15f
                ),
                StickerLayer(
                    id = "text",
                    image = TextSpec(text = "Hallo")
                )
            ),
            viewScale = 1.75f,
            viewOffset = Offset(4f, 8f)
        )
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(state)
            }
        }

        composeRule.onAllNodesWithText("175 %").assertCountEquals(1)
        composeRule.onNodeWithText("Raster").assertIsNotSelected()
        composeRule.onNodeWithText("Raster").performClick()
        composeRule.onNodeWithText("Raster").assertIsSelected()
    }

    @Test
    fun zoomBadgeRoundsViewScaleToPercent() {
        assertEquals("175 %", zoomBadgeText(1.75f))
        assertEquals("100 %", zoomBadgeText(1f))
        assertEquals("50 %", zoomBadgeText(0.5f))
    }

    @Test
    fun checkerboardAlternatesColors() {
        assertEquals(Color(0xFF2C3A47), checkerboardColor(0, 0))
        assertEquals(Color(0xFF3A4A5A), checkerboardColor(1, 0))
        assertEquals(Color(0xFF3A4A5A), checkerboardColor(0, 1))
        assertEquals(Color(0xFF2C3A47), checkerboardColor(1, 1))
    }
}
