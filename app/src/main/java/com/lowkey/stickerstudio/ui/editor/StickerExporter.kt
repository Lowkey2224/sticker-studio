package com.lowkey.stickerstudio.ui.editor

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.text.TextPaint
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import com.lowkey.stickerstudio.data.StickerSpecs
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class WebpExportResult(
    val data: ByteArray,
    val quality: Int,
    val width: Int,
    val height: Int,
    val withinLimit: Boolean
)

internal fun renderStickerComposite(
    state: EditorState,
    density: Float = 1f,
    scaledDensity: Float = density
): Bitmap {
    val sourceWidth = state.baseBitmap?.width ?: StickerSpecs.TARGET_EDGE_PX
    val sourceHeight = state.baseBitmap?.height ?: StickerSpecs.TARGET_EDGE_PX
    val (targetWidth, targetHeight) = StickerSpecs.targetSize(sourceWidth, sourceHeight)
    val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(targetWidth.toFloat() / sourceWidth, targetHeight.toFloat() / sourceHeight)
    val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    state.baseBitmap?.let { base ->
        canvas.drawBitmap(base.asAndroidBitmap(), 0f, 0f, bitmapPaint)
    }
    state.layers.forEach { layer ->
        canvas.save()
        canvas.translate(layer.offset.x, layer.offset.y)
        canvas.rotate(layer.rotation)
        canvas.scale(layer.scale, layer.scale)
        when (val image = layer.image) {
            is ImageSpec -> canvas.drawBitmap(
                image.bitmap.asAndroidBitmap(),
                0f,
                0f,
                bitmapPaint
            )
            is TextSpec -> drawTextLayer(
                canvas,
                image.text,
                textPaint(image.color.toArgb(), image.fontSizeSp, scaledDensity)
            )
            is EmojiSpec -> drawTextLayer(
                canvas,
                image.emoji,
                textPaint(
                    android.graphics.Color.WHITE,
                    image.fontSizeSp,
                    scaledDensity
                )
            )
        }
        canvas.restore()
    }
    return bitmap
}

internal fun encodeAdaptiveWebp(
    bitmap: Bitmap,
    maxBytes: Int = StickerSpecs.STATIC_MAX_BYTES
): WebpExportResult {
    require(maxBytes > 0)
    var lowestQualityResult: WebpExportResult? = null
    for (quality in 100 downTo 0 step 5) {
        val output = ByteArrayOutputStream()
        check(bitmap.compress(Bitmap.CompressFormat.WEBP, quality, output)) {
            "WEBP compression failed"
        }
        val result = WebpExportResult(
            data = output.toByteArray(),
            quality = quality,
            width = bitmap.width,
            height = bitmap.height,
            withinLimit = output.size() <= maxBytes
        )
        if (result.withinLimit) return result
        lowestQualityResult = result
    }
    return checkNotNull(lowestQualityResult)
}

internal fun writeWebpToUri(context: Context, uri: Uri, data: ByteArray) {
    val output = context.contentResolver.openOutputStream(uri)
        ?: throw IOException("Cannot open export destination")
    output.use { it.write(data) }
}

internal suspend fun saveWebpExport(
    context: Context,
    uri: Uri,
    data: ByteArray,
    packId: String?,
    emoji: String,
    onAddToPack: suspend (String, String, Uri) -> Unit
) {
    withContext(Dispatchers.IO) {
        if (packId != null && uri.scheme == "content") {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        writeWebpToUri(context, uri, data)
    }
    if (packId != null) {
        onAddToPack(packId, emoji.trim(), uri)
    }
}

internal fun formatFileSize(bytes: Int): String =
    if (bytes < 1024) {
        "$bytes B"
    } else {
        "${(bytes / 1024f).roundToInt()} KB"
    }

private fun drawTextLayer(canvas: Canvas, text: String, paint: TextPaint) {
    canvas.drawText(text, 0f, -paint.fontMetrics.top, paint)
}

private fun textPaint(
    color: Int,
    fontSizeSp: Float,
    scaledDensity: Float
): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = color
    textSize = fontSizeSp * scaledDensity
    typeface = Typeface.DEFAULT
}
