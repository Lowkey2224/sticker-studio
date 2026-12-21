package com.lowkey.stickerstudio.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorGeometryTest {
    private val textSize: (TextSpec) -> Size = { Size(100f, 50f) }

    @Test
    fun hitTestReturnsTopmostLayer() {
        val bottom = textLayer("bottom")
        val top = textLayer("top")

        val hit = hitTestLayer(
            layers = listOf(bottom, top),
            screenPoint = Offset(10f, 10f),
            viewScale = 1f,
            viewOffset = Offset.Zero,
            measureText = textSize
        )

        assertEquals("top", hit?.id)
    }

    @Test
    fun screenAndLayerCoordinatesRoundTripWithAllTransforms() {
        val layer = textLayer("layer").copy(
            offset = Offset(100f, 80f),
            scale = 2f,
            rotation = 35f
        )
        val localPoint = Offset(12f, 7f)

        val screenPoint = layerToScreen(
            layerPoint = localPoint,
            layer = layer,
            viewScale = 1.75f,
            viewOffset = Offset(9f, 14f)
        )
        val roundTrip = screenToLayer(
            screenPoint = screenPoint,
            layer = layer,
            viewScale = 1.75f,
            viewOffset = Offset(9f, 14f)
        )

        assertEquals(localPoint.x, roundTrip.x, 0.001f)
        assertEquals(localPoint.y, roundTrip.y, 0.001f)
    }

    @Test
    fun hitTestUsesInverseRotationAndViewTransform() {
        val layer = textLayer("layer").copy(
            offset = Offset(100f, 80f),
            scale = 2f,
            rotation = 35f
        )
        val inside = layerToScreen(Offset(12f, 7f), layer, 1.75f, Offset(9f, 14f))
        val outside = layerToScreen(Offset(120f, 7f), layer, 1.75f, Offset(9f, 14f))

        assertTrue(hitTestLayer(listOf(layer), inside, 1.75f, Offset(9f, 14f), textSize) != null)
        assertNull(hitTestLayer(listOf(layer), outside, 1.75f, Offset(9f, 14f), textSize))
    }

    @Test
    fun hitTestRejectsInvalidScalesAndOutsidePoints() {
        val layer = textLayer("layer")

        assertFalse(hitTestLayer(listOf(layer), Offset(-1f, 10f), 1f, Offset.Zero, textSize) != null)
        assertNull(hitTestLayer(listOf(layer), Offset(10f, 10f), 0f, Offset.Zero, textSize))
        assertNull(
            hitTestLayer(
                listOf(layer.copy(scale = 0f)),
                Offset(10f, 10f),
                1f,
                Offset.Zero,
                textSize
            )
        )
    }

    private fun textLayer(id: String) = StickerLayer(
        id = id,
        image = TextSpec(text = id)
    )
}
