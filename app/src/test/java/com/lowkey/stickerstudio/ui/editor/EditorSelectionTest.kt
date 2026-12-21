package com.lowkey.stickerstudio.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EditorSelectionTest {

    @Test
    fun selectionCornersIncludeLayerAndViewTransforms() {
        val layer = textLayer().copy(
            offset = Offset(100f, 80f),
            scale = 2f,
            rotation = 35f
        )
        val bounds = Size(100f, 50f)
        val viewOffset = Offset(9f, 14f)

        val geometry = selectionGeometry(layer, bounds, 1.75f, viewOffset)

        assertOffsetEquals(
            layerToScreen(Offset.Zero, layer, 1.75f, viewOffset),
            geometry.topLeft
        )
        assertOffsetEquals(
            layerToScreen(Offset(100f, 50f), layer, 1.75f, viewOffset),
            geometry.bottomRight
        )
    }

    @Test
    fun handleHitTestingUsesStrictRadiusAndNearestHandle() {
        val geometry = SelectionGeometry(
            topLeft = Offset(50f, 50f),
            topRight = Offset(150f, 50f),
            bottomRight = Offset(150f, 150f),
            bottomLeft = Offset(50f, 150f)
        )

        assertEquals(
            SelectionHandle.DELETE,
            hitTestSelectionHandle(Offset(97f, 50f), geometry, 48f)
        )
        assertNull(hitTestSelectionHandle(Offset(98f, 50f), geometry, 48f))
        assertEquals(
            SelectionHandle.TRANSFORM,
            hitTestSelectionHandle(Offset(150f, 150f), geometry, 200f)
        )
    }

    @Test
    fun transformHandleScalesInLayerCoordinatesUnderViewZoom() {
        val layer = transformedLayer()
        val viewOffset = Offset(9f, 14f)
        val down = layerToScreen(Offset(100f, 50f), layer, 1.75f, viewOffset)
        val session = SelectionTransformSession(layer, 1.75f, viewOffset, down)
        val target = layerToScreen(Offset(200f, 100f), layer, 1.75f, viewOffset)

        val action = session.advance(target)

        assertEquals("layer", action?.id)
        assertEquals(4f, action?.scale ?: 0f, 0.001f)
        assertEquals(35f, action?.rotation ?: 0f, 0.001f)
    }

    @Test
    fun transformHandleRotatesAroundLayerOrigin() {
        val layer = transformedLayer()
        val viewOffset = Offset(9f, 14f)
        val down = layerToScreen(Offset(100f, 50f), layer, 1.75f, viewOffset)
        val session = SelectionTransformSession(layer, 1.75f, viewOffset, down)
        val target = layerToScreen(Offset(-50f, 100f), layer, 1.75f, viewOffset)

        val action = session.advance(target)

        assertEquals(2f, action?.scale ?: 0f, 0.001f)
        assertEquals(125f, action?.rotation ?: 0f, 0.001f)
    }

    @Test
    fun transformHandleClampsScaleAndRejectsZeroLengthStart() {
        val layer = transformedLayer()
        val viewOffset = Offset(9f, 14f)
        val down = layerToScreen(Offset(100f, 50f), layer, 1.75f, viewOffset)
        val session = SelectionTransformSession(layer, 1.75f, viewOffset, down)
        val target = layerToScreen(Offset.Zero, layer, 1.75f, viewOffset)

        assertEquals(MinLayerScale, session.advance(target)?.scale ?: 0f, 0f)

        val zeroSession = SelectionTransformSession(
            layer,
            1.75f,
            viewOffset,
            layerToScreen(Offset.Zero, layer, 1.75f, viewOffset)
        )
        assertNull(zeroSession.advance(target))
    }

    private fun transformedLayer() = textLayer().copy(
        offset = Offset(100f, 80f),
        scale = 2f,
        rotation = 35f
    )

    private fun textLayer() = StickerLayer(
        id = "layer",
        image = TextSpec(text = "Hallo")
    )

    private fun assertOffsetEquals(expected: Offset, actual: Offset) {
        assertEquals(expected.x, actual.x, 0.001f)
        assertEquals(expected.y, actual.y, 0.001f)
    }
}
