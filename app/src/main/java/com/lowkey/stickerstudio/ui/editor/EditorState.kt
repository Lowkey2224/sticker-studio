package com.lowkey.stickerstudio.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

internal const val MinViewScale = 1f
internal const val MaxViewScale = 8f
internal const val MinLayerScale = 0.1f

sealed interface LayerImage

data class ImageSpec(val bitmap: ImageBitmap) : LayerImage

data class TextSpec(
    val text: String,
    val fontSizeSp: Float = 24f,
    val color: Color = Color.White
) : LayerImage

data class EmojiSpec(
    val emoji: String,
    val fontSizeSp: Float = 48f
) : LayerImage

data class StickerLayer(
    val id: String,
    val image: LayerImage,
    val offset: Offset = Offset.Zero,
    val scale: Float = 1f,
    val rotation: Float = 0f
)

enum class EditorMode {
    VIEW,
    OBJECT
}

data class EditorState(
    val layers: List<StickerLayer> = emptyList(),
    val selectedId: String? = null,
    val viewScale: Float = 1f,
    val viewOffset: Offset = Offset.Zero,
    val mode: EditorMode = EditorMode.VIEW,
    val baseBitmap: ImageBitmap? = null
)
