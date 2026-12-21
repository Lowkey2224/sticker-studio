package com.lowkey.stickerstudio.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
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
private val SelectionColor = Color(0xFF64B5EF)
private val DeleteHandleColor = Color(0xFFE06666)

@Composable
fun EditorCanvas(
    state: EditorState,
    modifier: Modifier = Modifier,
    onSelectLayer: (String?) -> Unit = {},
    onDeleteLayer: (String) -> Unit = {},
    onMoveLayer: (String, Offset) -> Unit = { _, _ -> },
    onTransformLayer: (String, Float, Float) -> Unit = { _, _, _ -> },
    onPanView: (Offset) -> Unit = {},
    onZoomView: (Float, Offset) -> Unit = { _, _ -> },
    onResetView: () -> Unit = {},
    onModeChange: (EditorMode) -> Unit = {}
) {
    var gridEnabled by remember { mutableStateOf(false) }
    var selectionBeforeDown by remember { mutableStateOf<String?>(null) }
    val textMeasurer = rememberTextMeasurer()
    val currentState = rememberUpdatedState(state)
    val currentOnSelect = rememberUpdatedState(onSelectLayer)
    val currentOnDelete = rememberUpdatedState(onDeleteLayer)
    val currentOnMove = rememberUpdatedState(onMoveLayer)
    val currentOnTransform = rememberUpdatedState(onTransformLayer)
    val currentOnPanView = rememberUpdatedState(onPanView)
    val currentOnZoomView = rememberUpdatedState(onZoomView)
    val currentOnResetView = rememberUpdatedState(onResetView)
    val currentOnModeChange = rememberUpdatedState(onModeChange)
    val measureLayer: (LayerImage) -> Size = { image ->
        measureLayerImage(textMeasurer, image)
    }

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag(EditorCanvasTestTag)
                .pointerInput(Unit) {
                    val handleHitRadius = 48.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val snapshot = currentState.value
                        val selectedLayer = snapshot.layers.firstOrNull {
                            it.id == snapshot.selectedId
                        }
                        val selection = if (snapshot.mode == EditorMode.OBJECT &&
                            selectedLayer != null
                        ) {
                            selectionGeometry(
                                layer = selectedLayer,
                                bounds = layerSize(selectedLayer, measureLayer),
                                viewScale = snapshot.viewScale,
                                viewOffset = snapshot.viewOffset
                            )
                        } else {
                            null
                        }
                        val activeHandle = selection?.let {
                            hitTestSelectionHandle(down.position, it, handleHitRadius)
                        }
                        val handleSession = if (activeHandle == SelectionHandle.TRANSFORM &&
                            selectedLayer != null
                        ) {
                            SelectionTransformSession(
                                initialLayer = selectedLayer,
                                viewScale = snapshot.viewScale,
                                viewOffset = snapshot.viewOffset,
                                downPosition = down.position
                            )
                        } else {
                            null
                        }
                        val hit = if (snapshot.mode == EditorMode.OBJECT &&
                            activeHandle == null
                        ) {
                            hitTestLayer(
                                layers = snapshot.layers,
                                screenPoint = down.position,
                                viewScale = snapshot.viewScale,
                                viewOffset = snapshot.viewOffset,
                                measureLayer = measureLayer
                            )
                        } else {
                            null
                        }
                        val session = EditorGestureSession(snapshot, hit)
                        session.start(down.id.value, down.position)
                        var handleDragging = false
                        val dispatch: (EditorGestureAction) -> Unit = { action ->
                            when (action) {
                                is EditorGestureAction.DeleteLayer ->
                                    currentOnDelete.value(action.id)
                                is EditorGestureAction.MoveLayer ->
                                    currentOnMove.value(action.id, action.delta)
                                is EditorGestureAction.TransformLayer ->
                                    currentOnTransform.value(
                                        action.id,
                                        action.scale,
                                        action.rotation
                                    )
                                is EditorGestureAction.PanView ->
                                    currentOnPanView.value(action.delta)
                                is EditorGestureAction.ZoomView ->
                                    currentOnZoomView.value(action.scale, action.focus)
                                is EditorGestureAction.ChangeMode ->
                                    currentOnModeChange.value(action.mode)
                            }
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val currentPositions = event.changes
                                .filter { it.pressed }
                                .associate { it.id.value to it.position }
                            val eventPosition = currentPositions.values.firstOrNull()
                                ?: event.changes.firstOrNull()?.position
                            if (eventPosition != null &&
                                (eventPosition - down.position).getDistance() >
                                viewConfiguration.touchSlop
                            ) {
                                handleDragging = true
                            }
                            if (handleSession != null && currentPositions.size == 1) {
                                handleSession.advance(currentPositions.values.single())?.let(dispatch)
                            } else if (activeHandle == null) {
                                session.advance(
                                    currentPositions = currentPositions,
                                    touchSlop = viewConfiguration.touchSlop
                                ).forEach(dispatch)
                            }
                            if (event.changes.none { it.pressed }) {
                                if (activeHandle == SelectionHandle.DELETE &&
                                    !handleDragging && selectedLayer != null
                                ) {
                                    dispatch(EditorGestureAction.DeleteLayer(selectedLayer.id))
                                }
                                if (activeHandle == null) {
                                    session.finish().forEach(dispatch)
                                }
                                break
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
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
                                    measureLayer = measureLayer
                                )
                                if (hit != null) {
                                    currentOnSelect.value(hit.id)
                                }
                            }
                        },
                        onDoubleTap = { position ->
                            val snapshot = currentState.value
                            when (snapshot.mode) {
                                EditorMode.VIEW -> currentOnResetView.value()
                                EditorMode.OBJECT -> {
                                    val hit = hitTestLayer(
                                        layers = snapshot.layers,
                                        screenPoint = position,
                                        viewScale = snapshot.viewScale,
                                        viewOffset = snapshot.viewOffset,
                                        measureLayer = measureLayer
                                    )
                                    currentOnSelect.value(
                                        if (hit?.id == selectionBeforeDown) null else hit?.id
                                    )
                                }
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
                state.baseBitmap?.let { bitmap -> drawImage(bitmap) }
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
                            is EmojiSpec -> drawText(
                                textMeasurer = textMeasurer,
                                text = image.emoji,
                                style = textStyle(image)
                            )
                        }
                    }
                }
            }

            if (gridEnabled) {
                drawGrid()
            }

            val selectedLayer = state.layers.firstOrNull { it.id == state.selectedId }
            if (selectedLayer != null && state.mode == EditorMode.OBJECT) {
                drawSelectionFrame(
                    selectionGeometry(
                        layer = selectedLayer,
                        bounds = layerSize(selectedLayer, measureLayer),
                        viewScale = state.viewScale,
                        viewOffset = state.viewOffset
                    )
                )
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

        IconButton(
            onClick = {
                onModeChange(
                    if (state.mode == EditorMode.VIEW) EditorMode.OBJECT else EditorMode.VIEW
                )
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag(EditorModeToggleTestTag)
                .semantics { contentDescription = "Modus wechseln" }
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = CircleShape
            ) {
                Text(
                    text = if (state.mode == EditorMode.VIEW) "✋" else "👆",
                    modifier = Modifier.padding(12.dp),
                    fontSize = 24.sp
                )
            }
        }
    }
}

private fun DrawScope.drawSelectionFrame(geometry: SelectionGeometry) {
    val strokeWidth = 2.dp.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
    val corners = listOf(
        geometry.topLeft,
        geometry.topRight,
        geometry.bottomRight,
        geometry.bottomLeft
    )
    corners.forEachIndexed { index, start ->
        drawLine(
            color = SelectionColor,
            start = start,
            end = corners[(index + 1) % corners.size],
            strokeWidth = strokeWidth,
            pathEffect = dash
        )
    }
    drawSelectionHandle(geometry.topLeft, DeleteHandleColor, true)
    drawSelectionHandle(geometry.bottomRight, SelectionColor, false)
}

private fun DrawScope.drawSelectionHandle(
    center: Offset,
    color: Color,
    isDelete: Boolean
) {
    val radius = 12.dp.toPx()
    val strokeWidth = 2.dp.toPx()
    drawCircle(color = color, radius = radius, center = center)
    if (isDelete) {
        val offset = 5.dp.toPx()
        drawLine(
            color = Color.White,
            start = center - Offset(offset, offset),
            end = center + Offset(offset, offset),
            strokeWidth = strokeWidth
        )
        drawLine(
            color = Color.White,
            start = center + Offset(-offset, offset),
            end = center + Offset(offset, -offset),
            strokeWidth = strokeWidth
        )
    } else {
        val start = center + Offset(-6.dp.toPx(), 6.dp.toPx())
        val end = center + Offset(6.dp.toPx(), -6.dp.toPx())
        drawLine(color = Color.White, start = start, end = end, strokeWidth = strokeWidth)
        drawLine(
            color = Color.White,
            start = end,
            end = end + Offset(-5.dp.toPx(), 0f),
            strokeWidth = strokeWidth
        )
        drawLine(
            color = Color.White,
            start = end,
            end = end + Offset(0f, 5.dp.toPx()),
            strokeWidth = strokeWidth
        )
    }
}

private fun textStyle(spec: TextSpec): TextStyle = TextStyle(
    color = spec.color,
    fontSize = spec.fontSizeSp.sp
)

private fun textStyle(spec: EmojiSpec): TextStyle = TextStyle(
    fontSize = spec.fontSizeSp.sp
)

private fun measureLayerImage(
    textMeasurer: TextMeasurer,
    image: LayerImage
): Size = when (image) {
    is ImageSpec -> Size(image.bitmap.width.toFloat(), image.bitmap.height.toFloat())
    is TextSpec -> measureText(textMeasurer, image.text, textStyle(image))
    is EmojiSpec -> measureText(textMeasurer, image.emoji, textStyle(image))
}

private fun measureText(
    textMeasurer: TextMeasurer,
    text: String,
    style: TextStyle
): Size {
    val result = textMeasurer.measure(text = text, style = style)
    return Size(result.size.width.toFloat(), result.size.height.toFloat())
}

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
internal const val EditorModeToggleTestTag = "editorModeToggle"

internal fun zoomBadgeText(viewScale: Float): String =
    "${(viewScale * 100).roundToInt()} %"
