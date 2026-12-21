package com.lowkey.stickerstudio.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.cos
import kotlin.math.sin

internal fun layerSize(
    layer: StickerLayer,
    measureText: (TextSpec) -> Size
): Size = when (val image = layer.image) {
    is ImageSpec -> Size(image.bitmap.width.toFloat(), image.bitmap.height.toFloat())
    is TextSpec -> measureText(image)
}

internal fun screenToLayer(
    screenPoint: Offset,
    layer: StickerLayer,
    viewScale: Float,
    viewOffset: Offset
): Offset {
    require(viewScale > 0f) { "viewScale must be positive" }
    require(layer.scale > 0f) { "layer.scale must be positive" }

    val viewPoint = (screenPoint - viewOffset) / viewScale
    return (viewPoint - layer.offset).rotateAroundOrigin(-layer.rotation) / layer.scale
}

internal fun layerToScreen(
    layerPoint: Offset,
    layer: StickerLayer,
    viewScale: Float,
    viewOffset: Offset
): Offset {
    val scaledPoint = Offset(
        layerPoint.x * layer.scale,
        layerPoint.y * layer.scale
    ).rotateAroundOrigin(layer.rotation)
    return viewOffset + (layer.offset + scaledPoint) * viewScale
}

internal fun hitTestLayer(
    layers: List<StickerLayer>,
    screenPoint: Offset,
    viewScale: Float,
    viewOffset: Offset,
    measureText: (TextSpec) -> Size
): StickerLayer? {
    if (viewScale <= 0f) return null

    return layers.asReversed().firstOrNull { layer ->
        if (layer.scale <= 0f) return@firstOrNull false
        val localPoint = screenToLayer(screenPoint, layer, viewScale, viewOffset)
        val bounds = layerSize(layer, measureText)
        localPoint.x >= 0f && localPoint.y >= 0f &&
            localPoint.x <= bounds.width && localPoint.y <= bounds.height
    }
}

internal fun Offset.rotateAroundOrigin(degrees: Float): Offset {
    val radians = Math.toRadians(degrees.toDouble())
    val cosine = cos(radians).toFloat()
    val sine = sin(radians).toFloat()
    return Offset(
        x = x * cosine - y * sine,
        y = x * sine + y * cosine
    )
}
