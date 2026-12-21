package com.lowkey.stickerstudio.data.telegram

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.lowkey.stickerstudio.data.Sticker
import com.lowkey.stickerstudio.data.StickerSpecs
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AndroidStickerDataLoaderTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun loadsPngBytesDimensionsMimeAndEmoji() = runTest {
        val file = File.createTempFile("sticker", ".png")
        try {
            val bitmap = Bitmap.createBitmap(512, 256, Bitmap.Config.ARGB_8888)
            file.outputStream().use { output ->
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
            }
            val sticker = Sticker("s1", "p1", file.absolutePath, " 🎉 ", 0)

            val upload = AndroidStickerDataLoader(context).load(sticker)

            assertEquals("image/png", upload.mimeType)
            assertEquals("sticker.png", upload.fileName)
            assertEquals(512, upload.width)
            assertEquals(256, upload.height)
            assertEquals("🎉", upload.emoji)
            assertTrue(upload.data.isNotEmpty())
        } finally {
            file.delete()
        }
    }

    @Test
    fun capsOversizedInputAtLimitPlusOne() = runTest {
        val file = File.createTempFile("large", ".webp")
        try {
            file.writeBytes(ByteArray(StickerSpecs.STATIC_MAX_BYTES + 100) { 1 })
            val sticker = Sticker("s1", "p1", file.absolutePath, "😀", 0)

            val upload = AndroidStickerDataLoader(context).load(sticker)

            assertEquals(StickerSpecs.STATIC_MAX_BYTES + 1, upload.data.size)
            assertEquals("application/octet-stream", upload.mimeType)
        } finally {
            file.delete()
        }
    }
}
