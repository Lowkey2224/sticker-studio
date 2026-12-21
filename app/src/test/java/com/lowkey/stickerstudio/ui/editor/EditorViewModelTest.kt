package com.lowkey.stickerstudio.ui.editor

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EditorViewModelTest {
    private lateinit var viewModel: EditorViewModel

    @Before
    fun setUp() {
        viewModel = EditorViewModel()
    }

    @Test
    fun addLayer_addsAndSelectsLayer() {
        val layer = textLayer("one")

        viewModel.addLayer(layer)

        assertEquals(listOf(layer), viewModel.state.value.layers)
        assertEquals("one", viewModel.state.value.selectedId)
    }

    @Test
    fun moveLayer_addsDeltaToOffset() {
        viewModel.addLayer(textLayer("one"))

        viewModel.moveLayer("one", Offset(10f, -5f))

        assertEquals(Offset(10f, -5f), viewModel.state.value.layers.single().offset)
    }

    @Test
    fun transformLayer_updatesScaleAndRotation() {
        viewModel.addLayer(textLayer("one"))

        viewModel.transformLayer("one", scale = 2f, rotation = 45f)

        val layer = viewModel.state.value.layers.single()
        assertEquals(2f, layer.scale, 0f)
        assertEquals(45f, layer.rotation, 0f)
    }

    @Test
    fun transformLayer_clampsScaleToVisibleMinimum() {
        viewModel.addLayer(textLayer("one"))

        viewModel.transformLayer("one", scale = 0f)

        assertEquals(MinLayerScale, viewModel.state.value.layers.single().scale, 0f)
    }

    @Test
    fun selectLayer_selectsExistingLayerAndClearsSelection() {
        viewModel.addLayer(textLayer("one"))
        viewModel.addLayer(textLayer("two"))

        viewModel.selectLayer("one")
        assertEquals("one", viewModel.state.value.selectedId)

        viewModel.selectLayer(null)
        assertNull(viewModel.state.value.selectedId)
    }


    @Test
    fun addTextLayer_createsAndSelectsNormalLayer() {
        val spec = TextSpec(text = "Hallo", fontSizeSp = 32f)

        viewModel.addTextLayer(spec, id = "text-id")

        val layer = viewModel.state.value.layers.single()
        assertEquals("text-id", layer.id)
        assertEquals(spec, layer.image)
        assertEquals("text-id", viewModel.state.value.selectedId)
    }

    @Test
    fun addEmojiLayer_createsSelectsAndGeneratesUniqueIds() {
        viewModel.addEmojiLayer("🎉", id = "emoji-id")
        viewModel.addTextLayer(TextSpec("Hallo"))

        val layers = viewModel.state.value.layers
        assertEquals(EmojiSpec("🎉"), layers[0].image)
        assertEquals("emoji-id", layers[0].id)
        assertEquals(2, layers.size)
        assertTrue(layers[0].id != layers[1].id)
        assertEquals(layers[1].id, viewModel.state.value.selectedId)
    }

    @Test(expected = IllegalArgumentException::class)
    fun addEmojiLayer_rejectsBlankEmoji() {
        viewModel.addEmojiLayer(" ")
    }

    @Test
    fun removeLayer_removesLayerAndClearsSelection() {
        viewModel.addLayer(textLayer("one"))

        viewModel.removeLayer("one")

        assertTrue(viewModel.state.value.layers.isEmpty())
        assertNull(viewModel.state.value.selectedId)
    }

    @Test
    fun undoRedo_restoresSnapshotsInOrder() {
        viewModel.addLayer(textLayer("one"))
        val afterAdd = viewModel.state.value
        viewModel.moveLayer("one", Offset(10f, 20f))
        val afterMove = viewModel.state.value

        assertTrue(viewModel.canUndo())
        assertFalse(viewModel.canRedo())
        assertTrue(viewModel.undo())
        assertEquals(afterAdd, viewModel.state.value)
        assertTrue(viewModel.canRedo())
        assertTrue(viewModel.undo())
        assertEquals(EditorState(), viewModel.state.value)
        assertFalse(viewModel.undo())

        assertTrue(viewModel.redo())
        assertEquals(afterAdd, viewModel.state.value)
        assertTrue(viewModel.redo())
        assertEquals(afterMove, viewModel.state.value)
        assertFalse(viewModel.redo())
    }

    @Test
    fun newMutation_clearsRedoSnapshots() {
        viewModel.addLayer(textLayer("one"))
        viewModel.moveLayer("one", Offset(10f, 20f))
        viewModel.undo()

        viewModel.transformLayer("one", scale = 2f)

        assertFalse(viewModel.redo())
    }

    @Test
    fun unknownLayerId_doesNotCreateUndoSnapshot() {
        viewModel.moveLayer("missing", Offset(10f, 20f))

        assertEquals(EditorState(), viewModel.state.value)
        assertFalse(viewModel.undo())
    }


    @Test
    fun viewControlsPanZoomClampAndReset() {
        viewModel.setMode(EditorMode.OBJECT)
        viewModel.panView(Offset(10f, 20f))
        viewModel.zoomView(2f, Offset(100f, 100f))

        assertEquals(EditorMode.OBJECT, viewModel.state.value.mode)
        assertEquals(2f, viewModel.state.value.viewScale, 0f)
        assertEquals(Offset(-80f, -60f), viewModel.state.value.viewOffset)

        viewModel.zoomView(100f, Offset.Zero)
        assertEquals(8f, viewModel.state.value.viewScale, 0f)
        viewModel.zoomView(0f, Offset.Zero)
        assertEquals(1f, viewModel.state.value.viewScale, 0f)

        viewModel.panView(Offset(5f, 5f))
        viewModel.resetView()
        assertEquals(1f, viewModel.state.value.viewScale, 0f)
        assertEquals(Offset.Zero, viewModel.state.value.viewOffset)
    }

    private fun textLayer(id: String) = StickerLayer(
        id = id,
        image = TextSpec(text = id)
    )
}
