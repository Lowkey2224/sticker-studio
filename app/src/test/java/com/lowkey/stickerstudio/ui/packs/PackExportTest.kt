package com.lowkey.stickerstudio.ui.packs

import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.data.Sticker
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.Collections
import java.util.zip.ZipFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PackExportTest {

    @Test
    fun exportFileNamesAreSanitizedAndOneBased() {
        assertEquals("My_Pack_1.webp", exportFileName(" My Pack ", 1))
        assertEquals("pack_2.webp", exportFileName(" *** ", 2))
        assertThrows(IllegalArgumentException::class.java) {
            exportFileName("Pack", 0)
        }
    }

    @Test
    fun copyStickerToOutputPreservesExactBytes() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val source = File.createTempFile("sticker-source", ".webp").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
        }
        val output = ByteArrayOutputStream()

        copyStickerToOutput(context, sticker("s1", source), output)

        assertEquals(listOf<Byte>(1, 2, 3, 4), output.toByteArray().toList())
        source.delete()
    }

    @Test
    fun createPackZipUsesOrderedWebpEntriesAndExactBytes() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val first = File.createTempFile("first", ".webp").apply { writeBytes(byteArrayOf(1)) }
        val second = File.createTempFile("second", ".webp").apply { writeBytes(byteArrayOf(2, 3)) }
        val outputDirectory = Files.createTempDirectory("pack-export").toFile()
        val stickers = listOf(
            sticker("s2", second, order = 1),
            sticker("s1", first, order = 0)
        )

        val zip = createPackZip(context, pack(), stickers, outputDirectory)

        assertEquals("My_Pack.zip", zip.name)
        ZipFile(zip).use { zipFile ->
            val entries = Collections.list(zipFile.entries())
            assertEquals(
                listOf("My_Pack_1.webp", "My_Pack_2.webp"),
                entries.map { it.name }
            )
            assertEquals(
                listOf<Byte>(1),
                zipFile.getInputStream(entries[0]).readBytes().toList()
            )
            assertEquals(
                listOf<Byte>(2, 3),
                zipFile.getInputStream(entries[1]).readBytes().toList()
            )
        }
        first.delete()
        second.delete()
        outputDirectory.deleteRecursively()
    }

    @Test
    fun shareIntentUsesZipMimeTypeAndReadOnlyFileProviderGrant() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val directory = File(context.cacheDir, "exports").apply { mkdirs() }
        val zip = File(directory, "My_Pack.zip").apply { writeBytes(byteArrayOf(1)) }

        val intent = buildShareIntent(context, zip)
        val uri = intent.extras?.get(Intent.EXTRA_STREAM) as? Uri

        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("application/zip", intent.type)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals("${context.packageName}.fileprovider", uri?.authority)
        zip.delete()
    }

    private fun pack() = Pack(
        id = "p1",
        name = "My Pack",
        emoji = "🎉",
        coverPath = null,
        createdAt = 1000L
    )

    private fun sticker(id: String, file: File, order: Int = 0) = Sticker(
        id = id,
        packId = "p1",
        filePath = file.absolutePath,
        emoji = "😀",
        order = order
    )
}
