package com.lowkey.stickerstudio.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performClick
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun baseBitmapRendersOnCanvas() {
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(EditorState(baseBitmap = ImageBitmap(2, 2)))
            }
        }

        composeRule.onAllNodesWithTag(EditorCanvasTestTag).assertCountEquals(1)
    }

    @Test
    fun downSelectsTopmostLayer() {
        val state = EditorState(
            layers = listOf(
                StickerLayer("bottom", TextSpec("Bottom")),
                StickerLayer("top", TextSpec("Top"))
            ),
            mode = EditorMode.OBJECT
        )
        var selectedId: String? = null
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(state, onSelectLayer = { selectedId = it })
            }
        }

        composeRule.onNodeWithTag(EditorCanvasTestTag).performTouchInput {
            down(Offset(5f, 5f))
            up()
        }

        assertEquals("top", selectedId)
    }


    @Test
    fun emojiLayerRendersAndUsesNormalHitTesting() {
        var selectedId: String? = null
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(
                    state = EditorState(
                        layers = listOf(StickerLayer("emoji", EmojiSpec("🎉"))),
                        mode = EditorMode.OBJECT
                    ),
                    onSelectLayer = { selectedId = it }
                )
            }
        }

        composeRule.onNodeWithTag(EditorCanvasTestTag).performTouchInput {
            down(Offset(5f, 5f))
            up()
        }

        assertEquals("emoji", selectedId)
    }

    @Test
    fun oneFingerDragMovesHitLayer() {
        val state = EditorState(
            layers = listOf(StickerLayer("layer", TextSpec("Hallo"))),
            mode = EditorMode.OBJECT,
            viewScale = 2f
        )
        var movedId: String? = null
        var movedDelta: Offset? = null
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(
                    state = state,
                    onMoveLayer = { id, delta ->
                        movedId = id
                        movedDelta = delta
                    }
                )
            }
        }

        composeRule.onNodeWithTag(EditorCanvasTestTag).performTouchInput {
            down(Offset(5f, 5f))
            moveBy(Offset(20f, 10f))
            up()
        }

        assertEquals("layer", movedId)
        assertNotNull(movedDelta)
        assertTrue(movedDelta!!.x > 0f)
        assertTrue(movedDelta!!.y > 0f)
    }

    @Test
    fun rotationGestureTransformsHitLayerWithoutChangingScale() {
        val state = EditorState(
            layers = listOf(StickerLayer("layer", TextSpec("Hallo"))),
            mode = EditorMode.OBJECT
        )
        var transformedId: String? = null
        var transformedScale = 1f
        var transformedRotation = 0f
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(
                    state = state,
                    onTransformLayer = { id, scale, rotation ->
                        transformedId = id
                        transformedScale = scale
                        transformedRotation = rotation
                    }
                )
            }
        }

        composeRule.onNodeWithTag(EditorCanvasTestTag).performTouchInput {
            down(0, Offset(5f, 5f))
            advanceEventTime(10)
            down(1, Offset(15f, 5f))
            advanceEventTime(10)
            moveTo(1, Offset(5f, 15f))
            advanceEventTime(10)
            up(1)
            up(0)
        }

        assertEquals("layer", transformedId)
        assertEquals(1f, transformedScale, 0f)
        assertTrue(transformedRotation > 0f)
    }

    @Test
    fun doubleTapSelectsPreviouslyUnselectedLayer() {
        val state = EditorState(
            layers = listOf(StickerLayer("layer", TextSpec("Hallo"))),
            mode = EditorMode.OBJECT
        )
        var selectedId: String? = null
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(state, onSelectLayer = { selectedId = it })
            }
        }

        composeRule.onNodeWithTag(EditorCanvasTestTag).performTouchInput {
            down(Offset(5f, 5f))
            up()
            advanceEventTime(50)
            down(Offset(5f, 5f))
            up()
        }

        assertEquals("layer", selectedId)
    }

    @Test
    fun doubleTapDeselectsPreviouslySelectedLayer() {
        val state = EditorState(
            layers = listOf(StickerLayer("layer", TextSpec("Hallo"))),
            selectedId = "layer",
            mode = EditorMode.OBJECT
        )
        var selectedId: String? = "layer"
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(state, onSelectLayer = { selectedId = it })
            }
        }

        composeRule.onNodeWithTag(EditorCanvasTestTag).performTouchInput {
            down(Offset(5f, 5f))
            up()
            advanceEventTime(50)
            down(Offset(5f, 5f))
            up()
        }

        assertNull(selectedId)
    }


    @Test
    fun modeToggleRequestsOppositeMode() {
        var requestedMode: EditorMode? = null
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(
                    state = EditorState(mode = EditorMode.VIEW),
                    onModeChange = { requestedMode = it }
                )
            }
        }

        composeRule.onNodeWithTag(EditorModeToggleTestTag).performClick()

        assertEquals(EditorMode.OBJECT, requestedMode)
    }

    @Test
    fun viewDragPansInsteadOfMovingLayers() {
        var pan: Offset? = null
        var moved = false
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(
                    state = EditorState(
                        layers = listOf(StickerLayer("layer", TextSpec("Hallo"))),
                        mode = EditorMode.VIEW
                    ),
                    onPanView = { pan = it },
                    onMoveLayer = { _, _ -> moved = true }
                )
            }
        }

        composeRule.onNodeWithTag(EditorCanvasTestTag).performTouchInput {
            down(Offset(5f, 5f))
            moveBy(Offset(20f, 10f))
            up()
        }

        assertEquals(Offset(20f, 10f), pan)
        assertFalse(moved)
    }

    @Test
    fun objectPinchTemporarilySwitchesToViewZoom() {
        val modes = mutableListOf<EditorMode>()
        var zoomScale = 1f
        var layerTransformed = false
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(
                    state = EditorState(
                        layers = listOf(StickerLayer("layer", TextSpec("Hallo"))),
                        mode = EditorMode.OBJECT
                    ),
                    onModeChange = { modes += it },
                    onZoomView = { scale, _ -> zoomScale = scale },
                    onTransformLayer = { _, _, _ -> layerTransformed = true }
                )
            }
        }

        composeRule.onNodeWithTag(EditorCanvasTestTag).performTouchInput {
            down(0, Offset(5f, 5f))
            advanceEventTime(10)
            down(1, Offset(15f, 5f))
            advanceEventTime(10)
            moveTo(1, Offset(5f, 25f))
            advanceEventTime(10)
            up(1)
            up(0)
        }

        assertEquals(EditorMode.VIEW, modes.firstOrNull())
        assertEquals(EditorMode.OBJECT, modes.lastOrNull())
        assertTrue(zoomScale > 1f)
        assertFalse(layerTransformed)
    }

    @Test
    fun doubleTapInViewModeResetsView() {
        var reset = false
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(
                    state = EditorState(viewScale = 2f, mode = EditorMode.VIEW),
                    onResetView = { reset = true }
                )
            }
        }

        composeRule.onNodeWithTag(EditorCanvasTestTag).performTouchInput {
            down(Offset(5f, 5f))
            up()
            advanceEventTime(50)
            down(Offset(5f, 5f))
            up()
        }

        assertTrue(reset)
    }


    @Test
    fun deleteHandleDeletesSelectedLayerOnClick() {
        val layer = imageLayer()
        var deletedId: String? = null
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(
                    state = selectedState(layer),
                    onDeleteLayer = { deletedId = it }
                )
            }
        }

        composeRule.onNodeWithTag(EditorCanvasTestTag).performTouchInput {
            down(Offset(50f, 50f))
            up()
        }

        assertEquals("layer", deletedId)
    }

    @Test
    fun transformHandleDragScalesSelectedLayer() {
        val layer = imageLayer()
        var transformedId: String? = null
        var transformedScale = 1f
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(
                    state = selectedState(layer),
                    onTransformLayer = { id, scale, _ ->
                        transformedId = id
                        transformedScale = scale
                    }
                )
            }
        }

        composeRule.onNodeWithTag(EditorCanvasTestTag).performTouchInput {
            down(Offset(150f, 150f))
            moveTo(Offset(200f, 200f))
            up()
        }

        assertEquals("layer", transformedId)
        assertEquals(1.5f, transformedScale, 0.001f)
    }

    @Test
    fun draggingDeleteHandleDoesNotDeleteLayer() {
        val layer = imageLayer()
        var deletedId: String? = null
        composeRule.setContent {
            StickerStudioTheme {
                EditorCanvas(
                    state = selectedState(layer),
                    onDeleteLayer = { deletedId = it }
                )
            }
        }

        composeRule.onNodeWithTag(EditorCanvasTestTag).performTouchInput {
            down(Offset(50f, 50f))
            moveTo(Offset(100f, 100f))
            up()
        }

        assertNull(deletedId)
    }

    private fun imageLayer() = StickerLayer(
        id = "layer",
        image = ImageSpec(ImageBitmap(100, 100)),
        offset = Offset(50f, 50f)
    )

    private fun selectedState(layer: StickerLayer) = EditorState(
        layers = listOf(layer),
        selectedId = layer.id,
        mode = EditorMode.OBJECT
    )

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
