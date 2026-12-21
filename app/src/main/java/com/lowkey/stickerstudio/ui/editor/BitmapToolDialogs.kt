package com.lowkey.stickerstudio.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun BaseBitmapTools(
    viewModel: EditorViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    BaseBitmapTools(
        bitmap = state.baseBitmap,
        onApplyBitmap = { viewModel.setBaseBitmap(it) },
        modifier = modifier
    )
}

@Composable
fun BaseBitmapTools(
    bitmap: ImageBitmap?,
    onApplyBitmap: (ImageBitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCutout by remember { mutableStateOf(false) }
    var showCrop by remember { mutableStateOf(false) }

    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { showCutout = true },
            enabled = bitmap != null,
            modifier = Modifier.testTag(CutoutToolTestTag)
        ) {
            Text("✂️ Freistellen")
        }
        Button(
            onClick = { showCrop = true },
            enabled = bitmap != null,
            modifier = Modifier.testTag(CropToolTestTag)
        ) {
            Text("🖼️ Zuschneiden")
        }
    }

    if (bitmap != null && showCutout) {
        CutoutToolDialog(
            bitmap = bitmap,
            onDismissRequest = { showCutout = false },
            onApply = {
                onApplyBitmap(it)
                showCutout = false
            }
        )
    }
    if (bitmap != null && showCrop) {
        CropToolDialog(
            bitmap = bitmap,
            onDismissRequest = { showCrop = false },
            onApply = {
                onApplyBitmap(it)
                showCrop = false
            }
        )
    }
}

@Composable
fun CutoutToolDialog(
    bitmap: ImageBitmap,
    onDismissRequest: () -> Unit,
    onApply: (ImageBitmap) -> Unit
) {
    var currentBitmap by remember(bitmap) { mutableStateOf(bitmap) }
    val history = remember(bitmap) { mutableStateListOf<ImageBitmap>() }
    var tolerance by remember { mutableStateOf(0.1f) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Freistellen") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    bitmap = currentBitmap,
                    contentDescription = "Freistellen",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(currentBitmap.width.toFloat() / currentBitmap.height)
                        .testTag(CutoutImageTestTag)
                        .pointerInput(currentBitmap, tolerance) {
                            detectTapGestures { position ->
                                val x = (position.x / size.width * currentBitmap.width)
                                    .toInt()
                                    .coerceIn(0, currentBitmap.width - 1)
                                val y = (position.y / size.height * currentBitmap.height)
                                    .toInt()
                                    .coerceIn(0, currentBitmap.height - 1)
                                val updated = removeColorFloodFill(
                                    currentBitmap,
                                    Offset(x.toFloat(), y.toFloat()),
                                    tolerance
                                )
                                if (updated !== currentBitmap) {
                                    history.add(currentBitmap)
                                    currentBitmap = updated
                                }
                            }
                        }
                )
                Text("Toleranz: ${(tolerance * 100).roundToInt()} %")
                Slider(
                    value = tolerance,
                    onValueChange = { tolerance = it },
                    valueRange = 0f..1f,
                    steps = 99,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(CutoutToleranceSliderTestTag)
                )
                TextButton(
                    onClick = {
                        if (history.isNotEmpty()) {
                            currentBitmap = history.removeAt(history.lastIndex)
                        }
                    },
                    enabled = history.isNotEmpty(),
                    modifier = Modifier.testTag(CutoutUndoTestTag)
                ) {
                    Text("Undo")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onApply(currentBitmap) },
                modifier = Modifier.testTag(ApplyBitmapToolTestTag)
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

@Composable
fun CropToolDialog(
    bitmap: ImageBitmap,
    onDismissRequest: () -> Unit,
    onApply: (ImageBitmap) -> Unit
) {
    var crop by remember(bitmap) {
        mutableStateOf(Rect(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat()))
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Zuschneiden") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(bitmap.width.toFloat() / bitmap.height)
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Zuschneiden",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    CropOverlay(
                        bitmapWidth = bitmap.width,
                        bitmapHeight = bitmap.height,
                        crop = crop,
                        onCropChange = { crop = it },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text("Ziehe die Ecken, um den Ausschnitt anzupassen.")
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onApply(cropBitmap(bitmap, crop)) },
                modifier = Modifier.testTag(ApplyBitmapToolTestTag)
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

@Composable
fun CropOverlay(
    bitmapWidth: Int,
    bitmapHeight: Int,
    crop: Rect,
    onCropChange: (Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentCrop = rememberUpdatedState(crop)
    val currentCallback = rememberUpdatedState(onCropChange)

    Canvas(
        modifier = modifier
            .testTag(CropOverlayTestTag)
            .pointerInput(bitmapWidth, bitmapHeight) {
                val hitRadius = 48.dp.toPx()
                val viewWidth = size.width.toFloat()
                val viewHeight = size.height.toFloat()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val corner = hitTestCropCorner(
                        position = down.position,
                        crop = currentCrop.value,
                        viewWidth = viewWidth,
                        viewHeight = viewHeight,
                        bitmapWidth = bitmapWidth,
                        bitmapHeight = bitmapHeight,
                        hitRadius = hitRadius
                    )
                    var latestCrop = currentCrop.value
                    var previousPosition = down.position
                    if (corner != null) down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: break
                        if (corner != null) {
                            val updated = dragCropCorner(
                                crop = latestCrop,
                                corner = corner,
                                delta = change.position - previousPosition,
                                viewWidth = viewWidth,
                                viewHeight = viewHeight,
                                bitmapWidth = bitmapWidth,
                                bitmapHeight = bitmapHeight
                            )
                            if (updated != latestCrop) {
                                latestCrop = updated
                                currentCallback.value(updated)
                            }
                            change.consume()
                        }
                        previousPosition = change.position
                        if (!change.pressed) break
                    }
                }
            }
    ) {
        val left = currentCrop.value.left / bitmapWidth * size.width
        val top = currentCrop.value.top / bitmapHeight * size.height
        val right = currentCrop.value.right / bitmapWidth * size.width
        val bottom = currentCrop.value.bottom / bitmapHeight * size.height
        drawRect(
            color = Color(0xFF64B5EF),
            topLeft = Offset(left, top),
            size = Size(right - left, bottom - top),
            style = Stroke(width = 2.dp.toPx())
        )
        CropCorner.entries.forEach { corner ->
            drawCircle(
                color = Color(0xFF64B5EF),
                radius = 8.dp.toPx(),
                center = cropCornerPosition(
                    crop = currentCrop.value,
                    corner = corner,
                    viewWidth = size.width.toFloat(),
                    viewHeight = size.height.toFloat(),
                    bitmapWidth = bitmapWidth,
                    bitmapHeight = bitmapHeight
                )
            )
        }
    }
}

internal const val CutoutToolTestTag = "cutoutTool"
internal const val CropToolTestTag = "cropTool"
internal const val CutoutImageTestTag = "cutoutImage"
internal const val CutoutToleranceSliderTestTag = "cutoutToleranceSlider"
internal const val CutoutUndoTestTag = "cutoutUndo"
internal const val CropOverlayTestTag = "cropOverlay"
internal const val ApplyBitmapToolTestTag = "applyBitmapTool"
