package com.lowkey.stickerstudio.ui.editor

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal fun removeColorFloodFill(
    source: ImageBitmap,
    tap: Offset,
    tolerance: Float
): ImageBitmap {
    val width = source.width
    val height = source.height
    val x = tap.x.toInt()
    val y = tap.y.toInt()
    if (x !in 0 until width || y !in 0 until height) return source

    val bitmap = checkNotNull(
        source.asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, true)
    )
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    val start = y * width + x
    val target = pixels[start]
    val threshold = tolerance.coerceIn(0f, 1f) * 255f
    val visited = BooleanArray(pixels.size)
    val queue = IntArray(pixels.size)
    var head = 0
    var tail = 0

    fun enqueue(index: Int) {
        if (!visited[index]) {
            visited[index] = true
            queue[tail] = index
            tail += 1
        }
    }

    enqueue(start)
    while (head < tail) {
        val index = queue[head]
        head += 1
        if (colorDistance(target, pixels[index]) > threshold) continue

        pixels[index] = Color.TRANSPARENT
        val pixelX = index % width
        val pixelY = index / width
        if (pixelX > 0) enqueue(index - 1)
        if (pixelX < width - 1) enqueue(index + 1)
        if (pixelY > 0) enqueue(index - width)
        if (pixelY < height - 1) enqueue(index + width)
    }

    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    return bitmap.asImageBitmap()
}

internal fun cropBitmap(source: ImageBitmap, crop: Rect): ImageBitmap {
    val rect = normalizeCropRect(crop, source.width, source.height)
    val left = rect.left.roundToInt().coerceIn(0, source.width - 1)
    val top = rect.top.roundToInt().coerceIn(0, source.height - 1)
    val right = rect.right.roundToInt().coerceIn(left + 1, source.width)
    val bottom = rect.bottom.roundToInt().coerceIn(top + 1, source.height)
    if (left == 0 && top == 0 && right == source.width && bottom == source.height) {
        return source
    }
    return Bitmap.createBitmap(
        source.asAndroidBitmap(),
        left,
        top,
        right - left,
        bottom - top
    ).asImageBitmap()
}

internal enum class CropCorner {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_RIGHT,
    BOTTOM_LEFT
}

internal fun cropCornerPosition(
    crop: Rect,
    corner: CropCorner,
    viewWidth: Float,
    viewHeight: Float,
    bitmapWidth: Int,
    bitmapHeight: Int
): Offset {
    val point = when (corner) {
        CropCorner.TOP_LEFT -> Offset(crop.left, crop.top)
        CropCorner.TOP_RIGHT -> Offset(crop.right, crop.top)
        CropCorner.BOTTOM_RIGHT -> Offset(crop.right, crop.bottom)
        CropCorner.BOTTOM_LEFT -> Offset(crop.left, crop.bottom)
    }
    return Offset(
        point.x / bitmapWidth * viewWidth,
        point.y / bitmapHeight * viewHeight
    )
}

internal fun hitTestCropCorner(
    position: Offset,
    crop: Rect,
    viewWidth: Float,
    viewHeight: Float,
    bitmapWidth: Int,
    bitmapHeight: Int,
    hitRadius: Float
): CropCorner? {
    val nearest = CropCorner.entries.minByOrNull { corner ->
        (position - cropCornerPosition(
            crop,
            corner,
            viewWidth,
            viewHeight,
            bitmapWidth,
            bitmapHeight
        )).getDistance()
    } ?: return null
    val distance = (position - cropCornerPosition(
        crop,
        nearest,
        viewWidth,
        viewHeight,
        bitmapWidth,
        bitmapHeight
    )).getDistance()
    return nearest.takeIf { distance < hitRadius }
}

internal fun dragCropCorner(
    crop: Rect,
    corner: CropCorner,
    delta: Offset,
    viewWidth: Float,
    viewHeight: Float,
    bitmapWidth: Int,
    bitmapHeight: Int
): Rect {
    if (viewWidth <= 0f || viewHeight <= 0f) return crop
    val deltaX = delta.x / viewWidth * bitmapWidth
    val deltaY = delta.y / viewHeight * bitmapHeight
    val updated = when (corner) {
        CropCorner.TOP_LEFT -> Rect(
            crop.left + deltaX,
            crop.top + deltaY,
            crop.right,
            crop.bottom
        )
        CropCorner.TOP_RIGHT -> Rect(
            crop.left,
            crop.top + deltaY,
            crop.right + deltaX,
            crop.bottom
        )
        CropCorner.BOTTOM_RIGHT -> Rect(
            crop.left,
            crop.top,
            crop.right + deltaX,
            crop.bottom + deltaY
        )
        CropCorner.BOTTOM_LEFT -> Rect(
            crop.left + deltaX,
            crop.top,
            crop.right,
            crop.bottom + deltaY
        )
    }
    return normalizeCropRect(updated, bitmapWidth, bitmapHeight)
}

internal fun normalizeCropRect(
    crop: Rect,
    bitmapWidth: Int,
    bitmapHeight: Int
): Rect {
    require(bitmapWidth > 0 && bitmapHeight > 0)
    val rawLeft = min(crop.left, crop.right)
    val rawRight = max(crop.left, crop.right)
    val rawTop = min(crop.top, crop.bottom)
    val rawBottom = max(crop.top, crop.bottom)
    val left = rawLeft.coerceIn(0f, bitmapWidth - 1f)
    val top = rawTop.coerceIn(0f, bitmapHeight - 1f)
    val right = rawRight.coerceIn(left + 1f, bitmapWidth.toFloat())
    val bottom = rawBottom.coerceIn(top + 1f, bitmapHeight.toFloat())
    return Rect(left, top, right, bottom)
}

private fun colorDistance(first: Int, second: Int): Float {
    val alpha = abs(Color.alpha(first) - Color.alpha(second))
    val red = abs(Color.red(first) - Color.red(second))
    val green = abs(Color.green(first) - Color.green(second))
    val blue = abs(Color.blue(first) - Color.blue(second))
    return max(max(alpha, red), max(green, blue)).toFloat()
}
