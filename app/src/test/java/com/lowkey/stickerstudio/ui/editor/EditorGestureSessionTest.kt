package com.lowkey.stickerstudio.ui.editor

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorGestureSessionTest {

    @Test
    fun viewModeOnePointerPansAfterTouchSlop() {
        val session = EditorGestureSession(EditorState(mode = EditorMode.VIEW), null)
        session.start(1L, Offset(5f, 5f))

        assertTrue(session.advance(mapOf(1L to Offset(6f, 5f)), 10f).isEmpty())
        assertEquals(
            listOf(EditorGestureAction.PanView(Offset(14f, 10f))),
            session.advance(mapOf(1L to Offset(20f, 15f)), 10f)
        )
    }

    @Test
    fun objectRotationKeepsLayerScale() {
        val layer = textLayer().copy(scale = 2f, rotation = 10f)
        val session = EditorGestureSession(
            EditorState(mode = EditorMode.OBJECT),
            layer
        )
        session.start(1L, Offset(5f, 5f))
        session.advance(twoPointers(Offset(15f, 5f)), 10f)

        val actions = session.advance(twoPointers(Offset(5f, 15f)), 10f)

        assertEquals(
            listOf(EditorGestureAction.TransformLayer("layer", 2f, 100f)),
            actions
        )
        assertTrue(session.finish().isEmpty())
    }

    @Test
    fun objectScalePinchSwitchesToViewAndRestoresMode() {
        val session = EditorGestureSession(
            EditorState(mode = EditorMode.OBJECT, viewScale = 2f),
            textLayer()
        )
        session.start(1L, Offset(5f, 5f))
        session.advance(twoPointers(Offset(15f, 5f)), 10f)

        val actions = session.advance(twoPointers(Offset(5f, 25f)), 10f)

        assertEquals(EditorGestureAction.ChangeMode(EditorMode.VIEW), actions[0])
        assertEquals(EditorGestureAction.PanView(Offset(-5f, 10f)), actions[1])
        assertEquals(
            EditorGestureAction.ZoomView(4f, Offset(5f, 15f)),
            actions[2]
        )
        assertEquals(
            listOf(EditorGestureAction.ChangeMode(EditorMode.OBJECT)),
            session.finish()
        )
    }

    @Test
    fun viewZoomIsClampedAndCanZoomBackOut() {
        val session = EditorGestureSession(
            EditorState(mode = EditorMode.VIEW, viewScale = 8f),
            null
        )
        session.start(1L, Offset(5f, 5f))
        session.advance(twoPointers(Offset(15f, 5f)), 10f)

        val zoomIn = session.advance(twoPointers(Offset(5f, 25f)), 10f)
        val zoomOut = session.advance(twoPointers(Offset(5f, 15f)), 10f)

        assertEquals(8f, zoomIn.filterIsInstance<EditorGestureAction.ZoomView>().single().scale, 0f)
        assertEquals(4f, zoomOut.filterIsInstance<EditorGestureAction.ZoomView>().single().scale, 0f)
    }

    private fun twoPointers(secondPosition: Offset) = mapOf(
        1L to Offset(5f, 5f),
        2L to secondPosition
    )

    private fun textLayer() = StickerLayer(
        id = "layer",
        image = TextSpec(text = "Hallo")
    )
}
