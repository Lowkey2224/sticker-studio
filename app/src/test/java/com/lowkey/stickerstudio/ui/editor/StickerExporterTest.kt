package com.lowkey.stickerstudio.ui.editor

import android.graphics.Bitmap
import android.net.Uri
import android.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import com.lowkey.stickerstudio.data.StickerSpecs
import java.io.File
import java.util.Random
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import androidx.test.core.app.ApplicationProvider

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StickerExporterTest {

    @Test
    fun renderUsesTelegramTargetSizeAndIgnoresViewTransforms() {
        val base = bitmap(32, 16, Color.RED).asImageBitmap()
        val state = EditorState(baseBitmap = base)
        val movedView = state.copy(
            viewScale = 8f,
            viewOffset = Offset(100f, 200f)
        )

        val first = renderStickerComposite(state)
        val second = renderStickerComposite(movedView)

        assertEquals(512, first.width)
        assertEquals(256, first.height)
        assertEquals(Color.RED, first.getPixel(0, 0))
        assertEquals(first.getPixel(0, 0), second.getPixel(0, 0))
        assertEquals(first.width, second.width)
        assertEquals(first.height, second.height)
    }

    @Test
    fun renderAppliesLayerTransformsButNotViewZoom() {
        val layer = StickerLayer(
            id = "layer",
            image = ImageSpec(bitmap(2, 2, Color.BLUE).asImageBitmap()),
            offset = Offset(20f, 20f),
            scale = 2f,
            rotation = 0f
        )
        val state = EditorState(layers = listOf(layer))

        val first = renderStickerComposite(state)
        val second = renderStickerComposite(
            state.copy(viewScale = 4f, viewOffset = Offset(50f, 50f))
        )

        assertEquals(Color.BLUE, first.getPixel(20, 20))
        assertEquals(first.getPixel(20, 20), second.getPixel(20, 20))
        assertEquals(Color.TRANSPARENT, first.getPixel(0, 0))
    }

    @Test
    fun renderSupportsTextAndEmojiLayers() {
        val state = EditorState(
            layers = listOf(
                StickerLayer("text", TextSpec("Hallo")),
                StickerLayer("emoji", EmojiSpec("🎉"))
            )
        )

        val result = renderStickerComposite(state)

        assertEquals(512, result.width)
        assertEquals(512, result.height)
    }

    @Test
    fun adaptiveWebpProducesRipfWebpWithinLimit() {
        val result = encodeAdaptiveWebp(bitmap(64, 64, Color.TRANSPARENT))

        assertTrue(result.withinLimit)
        assertTrue(result.data.size <= StickerSpecs.STATIC_MAX_BYTES)
        assertEquals('R', result.data[0].toInt().toChar())
        assertEquals('I', result.data[1].toInt().toChar())
        assertEquals('F', result.data[2].toInt().toChar())
        assertEquals('W', result.data[8].toInt().toChar())
        assertEquals('E', result.data[9].toInt().toChar())
        assertEquals('B', result.data[10].toInt().toChar())
        assertEquals('P', result.data[11].toInt().toChar())
    }

    @Test
    fun adaptiveWebpReducesQualityAndReportsImpossibleLimit() {
        val reduced = encodeAdaptiveWebp(noisyBitmap(512))
        val impossible = encodeAdaptiveWebp(noisyBitmap(128), maxBytes = 1)

        assertTrue(reduced.quality < 100)
        assertTrue(reduced.withinLimit)
        assertFalse(impossible.withinLimit)
        assertEquals(0, impossible.quality)
    }


    @Test
    fun writeWebpToUriWritesExactBytes() {
        val file = File.createTempFile("sticker-export", ".webp")
        val data = byteArrayOf(1, 2, 3, 4)

        writeWebpToUri(
            ApplicationProvider.getApplicationContext(),
            Uri.fromFile(file),
            data
        )

        assertArrayEquals(data, file.readBytes())
        file.delete()
    }

    @Test
    fun saveWebpExportWritesBeforeAddingTrimmedEmojiToPack() = runTest {
        val file = File.createTempFile("sticker-pack-export", ".webp")
        val data = byteArrayOf(4, 3, 2, 1)
        var added: Triple<String, String, Uri>? = null
        var bytesWhenAdded = 0

        saveWebpExport(
            context = ApplicationProvider.getApplicationContext(),
            uri = Uri.fromFile(file),
            data = data,
            packId = "p1",
            emoji = " 🎉 ",
            onAddToPack = { packId, emoji, uri ->
                bytesWhenAdded = file.readBytes().size
                added = Triple(packId, emoji, uri)
            }
        )

        assertArrayEquals(data, file.readBytes())
        assertEquals(data.size, bytesWhenAdded)
        assertEquals(Triple("p1", "🎉", Uri.fromFile(file)), added)
        file.delete()
    }

    @Test
    fun fileSizeFormattingUsesBytesAndKilobytes() {
        assertEquals("512 B", formatFileSize(512))
        assertEquals("1 KB", formatFileSize(1024))
        assertEquals("512 KB", formatFileSize(512 * 1024))
    }

    private fun bitmap(width: Int, height: Int, color: Int): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            eraseColor(color)
        }

    private fun noisyBitmap(size: Int): Bitmap {
        val random = Random(1234)
        val pixels = IntArray(size * size) {
            Color.rgb(random.nextInt(256), random.nextInt(256), random.nextInt(256))
        }
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, size, 0, 0, size, size)
        }
    }
}
