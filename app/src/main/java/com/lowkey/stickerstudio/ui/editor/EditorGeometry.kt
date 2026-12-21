package com.lowkey.stickerstudio.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

internal fun layerSize(
    layer: StickerLayer,
    measureLayer: (LayerImage) -> Size
): Size = when (val image = layer.image) {
    is ImageSpec -> Size(image.bitmap.width.toFloat(), image.bitmap.height.toFloat())
    is TextSpec, is EmojiSpec -> measureLayer(image)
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
    measureLayer: (LayerImage) -> Size
): StickerLayer? {
    if (viewScale <= 0f) return null

    return layers.asReversed().firstOrNull { layer ->
        if (layer.scale <= 0f) return@firstOrNull false
        val localPoint = screenToLayer(screenPoint, layer, viewScale, viewOffset)
        val bounds = layerSize(layer, measureLayer)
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

internal data class GestureTransformation(
    val pan: Offset,
    val zoom: Float,
    val rotation: Float
)

internal fun calculateGestureTransformation(
    previous: Map<Long, Offset>,
    current: Map<Long, Offset>
): GestureTransformation? {
    if (previous.size != current.size || current.isEmpty()) return null
    val commonIds = current.keys.filter { previous.containsKey(it) }
    if (commonIds.size != current.size) return null

    val pan = mapCentroid(current) - mapCentroid(previous)
    if (current.size == 1) {
        return GestureTransformation(pan = pan, zoom = 1f, rotation = 0f)
    }

    val firstId = commonIds[0]
    val secondId = commonIds[1]
    val previousVector = previous.getValue(secondId) - previous.getValue(firstId)
    val currentVector = current.getValue(secondId) - current.getValue(firstId)
    val previousDistance = previousVector.getDistance()
    val currentDistance = currentVector.getDistance()
    if (previousDistance == 0f || currentDistance == 0f) return null

    val previousAngle = Math.toDegrees(
        atan2(previousVector.y.toDouble(), previousVector.x.toDouble())
    ).toFloat()
    val currentAngle = Math.toDegrees(
        atan2(currentVector.y.toDouble(), currentVector.x.toDouble())
    ).toFloat()
    return GestureTransformation(
        pan = pan,
        zoom = currentDistance / previousDistance,
        rotation = normalizeAngle(currentAngle - previousAngle)
    )
}

internal fun normalizeAngle(degrees: Float): Float =
    ((degrees + 180f) % 360f + 360f) % 360f - 180f

private fun mapCentroid(positions: Map<Long, Offset>): Offset =
    positions.values.fold(Offset.Zero) { sum, position -> sum + position } /
        positions.size.toFloat()

internal sealed interface EditorGestureAction {
    data class DeleteLayer(val id: String) : EditorGestureAction
    data class MoveLayer(val id: String, val delta: Offset) : EditorGestureAction
    data class TransformLayer(
        val id: String,
        val scale: Float,
        val rotation: Float
    ) : EditorGestureAction
    data class PanView(val delta: Offset) : EditorGestureAction
    data class ZoomView(val scale: Float, val focus: Offset) : EditorGestureAction
    data class ChangeMode(val mode: EditorMode) : EditorGestureAction
}

internal class EditorGestureSession(
    private val initialState: EditorState,
    hitLayer: StickerLayer?
) {
    private val layerId = hitLayer?.id
    private var mode = initialState.mode
    private var currentLayerScale = hitLayer?.scale ?: 1f
    private var currentLayerRotation = hitLayer?.rotation ?: 0f
    private var currentViewScale = initialState.viewScale
    private var previousPositions: Map<Long, Offset> = emptyMap()
    private var dragDistance = 0f
    private var transformingLayer = false
    private var automaticViewMode = false

    fun start(pointerId: Long, position: Offset) {
        previousPositions = mapOf(pointerId to position)
    }

    fun advance(
        currentPositions: Map<Long, Offset>,
        touchSlop: Float
    ): List<EditorGestureAction> {
        val previous = previousPositions
        previousPositions = currentPositions
        val transformation = calculateGestureTransformation(previous, currentPositions)
            ?: return emptyList()
        val actions = mutableListOf<EditorGestureAction>()

        if (currentPositions.size == 1) {
            if (mode == EditorMode.VIEW) {
                dragDistance += transformation.pan.getDistance()
                if (dragDistance > touchSlop) {
                    actions += EditorGestureAction.PanView(transformation.pan)
                }
            } else if (!transformingLayer && layerId != null) {
                dragDistance += transformation.pan.getDistance()
                if (dragDistance > touchSlop) {
                    actions += EditorGestureAction.MoveLayer(
                        id = layerId,
                        delta = transformation.pan / initialState.viewScale
                    )
                }
            }
            return actions
        }

        if (mode == EditorMode.OBJECT && transformation.zoom != 1f) {
            mode = EditorMode.VIEW
            automaticViewMode = true
            actions += EditorGestureAction.ChangeMode(EditorMode.VIEW)
        }

        if (mode == EditorMode.VIEW) {
            if (transformation.pan != Offset.Zero) {
                actions += EditorGestureAction.PanView(transformation.pan)
            }
            if (transformation.zoom != 1f) {
                currentViewScale = (currentViewScale * transformation.zoom)
                    .coerceIn(MinViewScale, MaxViewScale)
                actions += EditorGestureAction.ZoomView(
                    scale = currentViewScale,
                    focus = mapCentroid(currentPositions)
                )
            }
        } else if (layerId != null &&
            (transformation.zoom != 1f || transformation.rotation != 0f)
        ) {
            transformingLayer = true
            currentLayerScale *= transformation.zoom
            currentLayerRotation += transformation.rotation
            actions += EditorGestureAction.TransformLayer(
                id = layerId,
                scale = currentLayerScale,
                rotation = currentLayerRotation
            )
        }
        return actions
    }

    fun finish(): List<EditorGestureAction> {
        if (!automaticViewMode) return emptyList()
        automaticViewMode = false
        return listOf(EditorGestureAction.ChangeMode(initialState.mode))
    }
}

internal enum class SelectionHandle {
    DELETE,
    TRANSFORM
}

internal data class SelectionGeometry(
    val topLeft: Offset,
    val topRight: Offset,
    val bottomRight: Offset,
    val bottomLeft: Offset
)

internal fun selectionGeometry(
    layer: StickerLayer,
    bounds: Size,
    viewScale: Float,
    viewOffset: Offset
): SelectionGeometry = SelectionGeometry(
    topLeft = layerToScreen(Offset.Zero, layer, viewScale, viewOffset),
    topRight = layerToScreen(Offset(bounds.width, 0f), layer, viewScale, viewOffset),
    bottomRight = layerToScreen(
        Offset(bounds.width, bounds.height),
        layer,
        viewScale,
        viewOffset
    ),
    bottomLeft = layerToScreen(Offset(0f, bounds.height), layer, viewScale, viewOffset)
)

internal fun hitTestSelectionHandle(
    screenPoint: Offset,
    geometry: SelectionGeometry,
    hitRadius: Float
): SelectionHandle? {
    val deleteDistance = (screenPoint - geometry.topLeft).getDistance()
    val transformDistance = (screenPoint - geometry.bottomRight).getDistance()
    return when {
        deleteDistance < hitRadius && deleteDistance <= transformDistance ->
            SelectionHandle.DELETE
        transformDistance < hitRadius -> SelectionHandle.TRANSFORM
        else -> null
    }
}

internal class SelectionTransformSession(
    private val initialLayer: StickerLayer,
    private val viewScale: Float,
    private val viewOffset: Offset,
    downPosition: Offset
) {
    private val initialLocal = screenToLayer(
        downPosition,
        initialLayer,
        viewScale,
        viewOffset
    )
    private val initialDistance = initialLocal.getDistance()
    private val initialAngle = Math.toDegrees(
        atan2(initialLocal.y.toDouble(), initialLocal.x.toDouble())
    ).toFloat()

    fun advance(screenPosition: Offset): EditorGestureAction.TransformLayer? {
        if (initialDistance == 0f) return null
        val currentLocal = screenToLayer(
            screenPosition,
            initialLayer,
            viewScale,
            viewOffset
        )
        val currentDistance = currentLocal.getDistance()
        val currentAngle = Math.toDegrees(
            atan2(currentLocal.y.toDouble(), currentLocal.x.toDouble())
        ).toFloat()
        return EditorGestureAction.TransformLayer(
            id = initialLayer.id,
            scale = (initialLayer.scale * currentDistance / initialDistance)
                .coerceAtLeast(MinLayerScale),
            rotation = initialLayer.rotation + normalizeAngle(currentAngle - initialAngle)
        )
    }
}
