package com.lowkey.stickerstudio.data

import kotlin.math.roundToInt

object StickerSpecs {
    const val TARGET_EDGE_PX: Int = 512
    const val STATIC_MAX_BYTES: Int = 512 * 1024
    const val STATIC_PACK_MAX_STICKERS: Int = 120
    const val ANIMATED_MAX_BYTES: Int = 64 * 1024
    const val VIDEO_MAX_BYTES: Int = 256 * 1024
    const val VIDEO_MAX_DURATION_SECONDS: Int = 3

    val STATIC = StickerSpec(
        formats = setOf("PNG", "WEBP"),
        maxEdgePx = TARGET_EDGE_PX,
        maxBytes = STATIC_MAX_BYTES
    )

    val ANIMATED = StickerSpec(
        formats = setOf("TGS"),
        maxEdgePx = TARGET_EDGE_PX,
        maxBytes = ANIMATED_MAX_BYTES
    )

    val VIDEO = StickerSpec(
        formats = setOf("WEBM", "VP9"),
        maxEdgePx = TARGET_EDGE_PX,
        maxBytes = VIDEO_MAX_BYTES,
        maxDurationSeconds = VIDEO_MAX_DURATION_SECONDS
    )

    fun targetSize(w: Int, h: Int): Pair<Int, Int> {
        require(w > 0) { "Width must be positive: $w" }
        require(h > 0) { "Height must be positive: $h" }

        val scale = TARGET_EDGE_PX.toFloat() / maxOf(w, h).toFloat()
        val width = (w * scale).roundToInt().coerceAtLeast(1)
        val height = (h * scale).roundToInt().coerceAtLeast(1)
        return width to height
    }
}

data class StickerSpec(
    val formats: Set<String>,
    val maxEdgePx: Int,
    val maxBytes: Int,
    val maxDurationSeconds: Int? = null
)
