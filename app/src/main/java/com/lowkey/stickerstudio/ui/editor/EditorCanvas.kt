package com.lowkey.stickerstudio.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val CheckerTileSizePx = 25f
private val CheckerColorA = Color(0xFF2C3A47)
private val CheckerColorB = Color(0xFF3A4A5A)
private val GridColor = Color.White.copy(alpha = 0.12f)

@Composable
fun EditorCanvas(
    state: EditorState,
    modifier: Modifier = Modifier,
    onSelectLayer: (String?) -> Unit = {},
    onMoveLayer: (String, Offset) -> Unit = { _, _ -> },
    onTransformLayer: (String, Float, Float) -> Unit = { _, _, _ -> }
) {
    var gridEnabled by remember { mutableStateOf(false) }
    var gestureLayerId by remember { mutableStateOf<String?>(null) }
    var selectionBeforeDown by remember { mutableStateOf<String?>(null) }
    val textMeasurer = rememberTextMeasurer()
    val currentState = rememberUpdatedState(state)
    val currentOnSelect = rememberUpdatedState(onSelectLayer)
    val currentOnMove = rememberUpdatedState(onMoveLayer)
    val currentOnTransform = rememberUpdatedState(onTransformLayer)
    val measureText: (TextSpec) -> Size = { spec ->
        val result = textMeasurer.measure(
            text = spec.text,
            style = textStyle(spec)
        )
        Size(result.size.width.toFloat(), result.size.height.toFloat())
    }

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag(EditorCanvasTestTag)
                .pointerInput(state.mode) {
                    if (currentState.value.mode != EditorMode.OBJECT) {
                        return@pointerInput
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val snapshot = currentState.value
                        val hit = hitTestLayer(
                            layers = snapshot.layers,
                            screenPoint = down.position,
                            viewScale = snapshot.viewScale,
                            viewOffset = snapshot.viewOffset,
                            measureText = measureText
                        )
                        gestureLayerId = hit?.id
                        val initialScale = hit?.scale ?: 1f
                        val initialRotation = hit?.rotation ?: 0f
                        var previousPositions = mapOf(down.id.value to down.position)
                        var cumulativeZoom = 1f
                        var cumulativeRotation = 0f
                        var dragDistance = 0f
                        var transforming = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val currentPositions = event.changes
                                .filter { it.pressed }
                                .associate { it.id.value to it.position }
                            val transformation = calculateGestureTransformation(
                                previousPositions,
                                currentPositions
                            )
                            val layerId = gestureLayerId
                            if (transformation != null && layerId != null &&
                                currentState.value.mode == EditorMode.OBJECT
                            ) {
                                if (currentPositions.size == 1) {
                                    if (!transforming) {
                                        dragDistance += transformation.pan.getDistance()
                                        if (dragDistance > viewConfiguration.touchSlop) {
                                            currentOnMove.value(
                                                layerId,
                                                transformation.pan / snapshot.viewScale
                                            )
                                        }
                                    }
                                } else {
                                    if (transformation.zoom != 1f ||
                                        transformation.rotation != 0f
                                    ) {
                                        transforming = true
                                    }
                                    if (transforming) {
                                        cumulativeZoom *= transformation.zoom
                                        cumulativeRotation += transformation.rotation
                                        currentOnTransform.value(
                                            layerId,
                                            initialScale * cumulativeZoom,
                                            initialRotation + cumulativeRotation
                                        )
                                    }
                                }
                            }
                            previousPositions = currentPositions
                            if (event.changes.none { it.pressed }) break
                        }
                    }
                }
                .pointerInput(state.mode) {
                    if (currentState.value.mode != EditorMode.OBJECT) {
                        return@pointerInput
                    }
                    detectTapGestures(
                        onPress = { position ->
                            val snapshot = currentState.value
                            if (snapshot.mode == EditorMode.OBJECT) {
                                selectionBeforeDown = snapshot.selectedId
                                val hit = hitTestLayer(
                                    layers = snapshot.layers,
                                    screenPoint = position,
                                    viewScale = snapshot.viewScale,
                                    viewOffset = snapshot.viewOffset,
                                    measureText = measureText
                                )
                                gestureLayerId = hit?.id
                                if (hit != null) {
                                    currentOnSelect.value(hit.id)
                                }
                            }
                        },
                        onDoubleTap = { position ->
                            val snapshot = currentState.value
                            if (snapshot.mode == EditorMode.OBJECT) {
                                val hit = hitTestLayer(
                                    layers = snapshot.layers,
                                    screenPoint = position,
                                    viewScale = snapshot.viewScale,
                                    viewOffset = snapshot.viewOffset,
                                    measureText = measureText
                                )
                                currentOnSelect.value(
                                    if (hit?.id == selectionBeforeDown) null else hit?.id
                                )
                            }
                        }
                    )
                }
        ) {
            drawCheckerboard()

            withTransform({
                translate(state.viewOffset.x, state.viewOffset.y)
                scale(state.viewScale, state.viewScale, pivot = Offset.Zero)
            }) {
                state.layers.forEach { layer ->
                    withTransform({
                        translate(layer.offset.x, layer.offset.y)
                        rotate(layer.rotation, pivot = Offset.Zero)
                        scale(layer.scale, layer.scale, pivot = Offset.Zero)
                    }) {
                        when (val image = layer.image) {
                            is ImageSpec -> drawImage(image.bitmap)
                            is TextSpec -> drawText(
                                textMeasurer = textMeasurer,
                                text = image.text,
                                style = textStyle(image)
                            )
                        }
                    }
                }
            }

            if (gridEnabled) {
                drawGrid()
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = gridEnabled,
                onClick = { gridEnabled = !gridEnabled },
                label = { Text("Raster") }
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = zoomBadgeText(state.viewScale),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

private fun textStyle(spec: TextSpec): TextStyle = TextStyle(
    color = spec.color,
    fontSize = spec.fontSizeSp.sp
)

private fun DrawScope.drawCheckerboard() {
    val columns = ceil(size.width / CheckerTileSizePx).toInt()
    val rows = ceil(size.height / CheckerTileSizePx).toInt()
    for (row in 0 until rows) {
        for (column in 0 until columns) {
            drawRect(
                color = checkerboardColor(column, row),
                topLeft = Offset(
                    column * CheckerTileSizePx,
                    row * CheckerTileSizePx
                ),
                size = Size(CheckerTileSizePx, CheckerTileSizePx)
            )
        }
    }
}

private fun DrawScope.drawGrid() {
    var x = 0f
    while (x <= size.width) {
        drawLine(
            color = GridColor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 1f
        )
        x += CheckerTileSizePx
    }
    var y = 0f
    while (y <= size.height) {
        drawLine(
            color = GridColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f
        )
        y += CheckerTileSizePx
    }
}

internal fun checkerboardColor(column: Int, row: Int): Color =
    if ((column + row) % 2 == 0) CheckerColorA else CheckerColorB

internal const val EditorCanvasTestTag = "editorCanvas"

internal fun zoomBadgeText(viewScale: Float): String =
    "${(viewScale * 100).roundToInt()} %"
