package com.lowkey.stickerstudio.ui.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.lowkey.stickerstudio.data.StickerSpecs
import java.util.UUID
import kotlin.math.roundToInt

internal data class DrawStroke(
    val points: List<Offset>,
    val color: Color,
    val widthFraction: Float
)

@Composable
fun DrawTool(
    viewModel: EditorViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    var showDialog by remember { mutableStateOf(false) }

    Button(
        onClick = { showDialog = true },
        modifier = modifier.testTag(DrawToolTestTag)
    ) {
        Text("✏️ Zeichnen")
    }
    if (showDialog) {
        DrawToolDialog(
            bitmapWidth = state.baseBitmap?.width ?: StickerSpecs.TARGET_EDGE_PX,
            bitmapHeight = state.baseBitmap?.height ?: StickerSpecs.TARGET_EDGE_PX,
            onDismissRequest = { showDialog = false },
            onApply = { bitmap ->
                viewModel.addLayer(
                    StickerLayer(
                        id = UUID.randomUUID().toString(),
                        image = ImageSpec(bitmap)
                    )
                )
                showDialog = false
            }
        )
    }
}

@Composable
fun DrawToolDialog(
    bitmapWidth: Int,
    bitmapHeight: Int,
    onDismissRequest: () -> Unit,
    onApply: (ImageBitmap) -> Unit
) {
    require(bitmapWidth > 0 && bitmapHeight > 0)
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    val currentPoints = remember { mutableStateListOf<Offset>() }
    var color by remember { mutableStateOf(Color.White) }
    var activeColor by remember { mutableStateOf(Color.White) }
    var strokeWidth by remember { mutableStateOf(12f) }
    var activeWidthFraction by remember { mutableStateOf(0f) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Zeichnen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(bitmapWidth.toFloat() / bitmapHeight.toFloat())
                        .background(Color(0xFF2C3A47))
                        .testTag(DrawingCanvasTestTag)
                        .pointerInput(color, strokeWidth) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                currentPoints.clear()
                                currentPoints.add(down.position.normalized(size))
                                activeColor = color
                                activeWidthFraction = strokeWidth.dp.toPx() / size.width
                                down.consume()
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull {
                                        it.id == down.id
                                    } ?: break
                                    val point = change.position.normalized(size)
                                    if (currentPoints.lastOrNull() != point) {
                                        currentPoints.add(point)
                                    }
                                    change.consume()
                                    if (!change.pressed) {
                                        strokes.add(
                                            DrawStroke(
                                                points = currentPoints.toList(),
                                                color = activeColor,
                                                widthFraction = activeWidthFraction
                                            )
                                        )
                                        currentPoints.clear()
                                        break
                                    }
                                }
                            }
                        }
                ) {
                    strokes.forEach { drawStroke(it, size) }
                    if (currentPoints.isNotEmpty()) {
                        drawStroke(
                            DrawStroke(
                                points = currentPoints.toList(),
                                color = activeColor,
                                widthFraction = activeWidthFraction
                            ),
                            size
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DrawColorOptions) { option ->
                        FilterChip(
                            selected = color == option.second,
                            onClick = { color = option.second },
                            label = { Text(option.first) }
                        )
                    }
                }
                Text("Strichstärke: ${strokeWidth.roundToInt()} dp")
                Slider(
                    value = strokeWidth,
                    onValueChange = { strokeWidth = it },
                    valueRange = 4f..32f,
                    steps = 27,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(DrawingWidthTestTag)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = { strokes.removeAt(strokes.lastIndex) },
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier.testTag(DrawingUndoTestTag)
                    ) {
                        Text("Undo")
                    }
                    TextButton(
                        onClick = {
                            strokes.clear()
                            currentPoints.clear()
                        },
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier.testTag(DrawingClearTestTag)
                    ) {
                        Text("Leeren")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onApply(renderDrawing(bitmapWidth, bitmapHeight, strokes.toList()))
                },
                enabled = strokes.isNotEmpty(),
                modifier = Modifier.testTag(ApplyDrawingTestTag)
            ) {
                Text("Übernehmen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Abbrechen")
            }
        }
    )
}

internal fun renderDrawing(
    bitmapWidth: Int,
    bitmapHeight: Int,
    strokes: List<DrawStroke>
): ImageBitmap {
    require(bitmapWidth > 0 && bitmapHeight > 0)
    val bitmap = Bitmap.createBitmap(
        bitmapWidth,
        bitmapHeight,
        Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    strokes.forEach { stroke ->
        if (stroke.points.isEmpty()) return@forEach
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stroke.color.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = stroke.widthFraction * bitmapWidth
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val first = stroke.points.first()
        if (stroke.points.size == 1) {
            canvas.drawPoint(
                first.x * bitmapWidth,
                first.y * bitmapHeight,
                paint
            )
        } else {
            val path = android.graphics.Path()
            path.moveTo(first.x * bitmapWidth, first.y * bitmapHeight)
            stroke.points.drop(1).forEach {
                path.lineTo(it.x * bitmapWidth, it.y * bitmapHeight)
            }
            canvas.drawPath(path, paint)
        }
    }
    return bitmap.asImageBitmap()
}

private fun DrawScope.drawStroke(stroke: DrawStroke, size: Size) {
    if (stroke.points.isEmpty()) return
    val width = stroke.widthFraction * size.width
    val first = stroke.points.first()
    if (stroke.points.size == 1) {
        drawCircle(
            color = stroke.color,
            radius = width / 2f,
            center = Offset(first.x * size.width, first.y * size.height)
        )
        return
    }
    val path = Path()
    path.moveTo(first.x * size.width, first.y * size.height)
    stroke.points.drop(1).forEach {
        path.lineTo(it.x * size.width, it.y * size.height)
    }
    drawPath(
        path = path,
        color = stroke.color,
        style = Stroke(
            width = width,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

private fun Offset.normalized(size: IntSize): Offset = Offset(
    x / size.width,
    y / size.height
)

private val DrawColorOptions = listOf(
    "Weiß" to Color.White,
    "Rot" to Color(0xFFE06666),
    "Blau" to Color(0xFF64B5EF),
    "Gelb" to Color(0xFFFFD54F)
)

internal const val DrawToolTestTag = "drawTool"
internal const val DrawingCanvasTestTag = "drawingCanvas"
internal const val DrawingWidthTestTag = "drawingWidth"
internal const val DrawingUndoTestTag = "drawingUndo"
internal const val DrawingClearTestTag = "drawingClear"
internal const val ApplyDrawingTestTag = "applyDrawing"
