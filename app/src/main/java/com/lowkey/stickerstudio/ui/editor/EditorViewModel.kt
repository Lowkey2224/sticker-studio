package com.lowkey.stickerstudio.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class EditorViewModel(
    initialBitmapLoader: (suspend () -> ImageBitmap?)? = null
) : ViewModel() {
    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    private val undoSnapshots = ArrayDeque<EditorState>()
    private val redoSnapshots = ArrayDeque<EditorState>()

    init {
        if (initialBitmapLoader != null) {
            viewModelScope.launch {
                val bitmap = try {
                    initialBitmapLoader()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
                if (bitmap != null && _state.value.baseBitmap == null) {
                    setBaseBitmap(bitmap)
                }
            }
        }
    }

    fun setBaseBitmap(bitmap: ImageBitmap) {
        mutate { current -> current.copy(baseBitmap = bitmap) }
    }

    fun addLayer(layer: StickerLayer) {
        mutate { current ->
            check(current.layers.none { it.id == layer.id }) {
                "Duplicate layer id: ${layer.id}"
            }
            current.copy(
                layers = current.layers + layer,
                selectedId = layer.id
            )
        }
    }

    fun addTextLayer(spec: TextSpec, id: String = UUID.randomUUID().toString()) {
        addLayer(StickerLayer(id = id, image = spec))
    }

    fun addEmojiLayer(emoji: String, id: String = UUID.randomUUID().toString()) {
        require(emoji.isNotBlank()) { "Emoji must not be blank" }
        addLayer(StickerLayer(id = id, image = EmojiSpec(emoji = emoji)))
    }

    fun removeLayer(id: String) {
        mutate { current ->
            val layers = current.layers.filterNot { it.id == id }
            if (layers.size == current.layers.size) {
                current
            } else {
                current.copy(
                    layers = layers,
                    selectedId = current.selectedId?.takeIf { selectedId ->
                        layers.any { it.id == selectedId }
                    }
                )
            }
        }
    }

    fun selectLayer(id: String?) {
        mutate { current ->
            when {
                id == null -> current.copy(selectedId = null)
                current.layers.none { it.id == id } -> current
                else -> current.copy(selectedId = id)
            }
        }
    }

    fun moveLayer(id: String, delta: Offset) {
        updateLayer(id) { layer ->
            layer.copy(offset = layer.offset + delta)
        }
    }

    fun transformLayer(id: String, scale: Float? = null, rotation: Float? = null) {
        updateLayer(id) { layer ->
            layer.copy(
                scale = (scale ?: layer.scale).coerceAtLeast(MinLayerScale),
                rotation = rotation ?: layer.rotation
            )
        }
    }

    fun setMode(mode: EditorMode) {
        mutate { current -> current.copy(mode = mode) }
    }

    fun panView(delta: Offset) {
        mutate { current ->
            current.copy(viewOffset = current.viewOffset + delta)
        }
    }

    fun zoomView(scale: Float, focus: Offset) {
        mutate { current ->
            if (current.viewScale <= 0f) {
                current
            } else {
                val newScale = scale.coerceIn(MinViewScale, MaxViewScale)
                val scaleRatio = newScale / current.viewScale
                current.copy(
                    viewScale = newScale,
                    viewOffset = focus - (focus - current.viewOffset) * scaleRatio
                )
            }
        }
    }

    fun resetView() {
        mutate { current ->
            current.copy(viewScale = MinViewScale, viewOffset = Offset.Zero)
        }
    }

    fun canUndo(): Boolean = undoSnapshots.isNotEmpty()

    fun canRedo(): Boolean = redoSnapshots.isNotEmpty()

    fun undo(): Boolean {
        if (undoSnapshots.isEmpty()) return false

        val snapshot = undoSnapshots.removeLast()
        redoSnapshots.addLast(_state.value)
        _state.value = snapshot
        return true
    }

    fun redo(): Boolean {
        if (redoSnapshots.isEmpty()) return false

        val snapshot = redoSnapshots.removeLast()
        undoSnapshots.addLast(_state.value)
        _state.value = snapshot
        return true
    }

    private fun updateLayer(id: String, transform: (StickerLayer) -> StickerLayer) {
        mutate { current ->
            if (current.layers.none { it.id == id }) {
                current
            } else {
                current.copy(
                    layers = current.layers.map { layer ->
                        if (layer.id == id) transform(layer) else layer
                    }
                )
            }
        }
    }

    private fun mutate(update: (EditorState) -> EditorState) {
        val current = _state.value
        val updated = update(current)
        if (updated == current) return

        undoSnapshots.addLast(current)
        redoSnapshots.clear()
        _state.value = updated
    }
}
