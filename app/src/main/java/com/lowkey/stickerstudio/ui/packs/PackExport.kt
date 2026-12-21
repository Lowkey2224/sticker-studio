package com.lowkey.stickerstudio.ui.packs

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.data.Sticker
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class PackExportResult(
    val packId: String,
    val fileUris: List<Uri>
)

internal fun exportFileName(packName: String, index: Int): String {
    require(index >= 1)
    return "${sanitizedPackName(packName)}_$index.webp"
}

internal fun sanitizedPackName(packName: String): String = packName.trim()
    .replace(Regex("[^A-Za-z0-9_-]+"), "_")
    .trim('_')
    .ifBlank { "pack" }

internal fun exportPackToFolder(
    context: Context,
    pack: Pack,
    stickers: List<Sticker>,
    treeUri: Uri
): List<Uri> {
    val resolver = context.contentResolver
    return stickers.sortedBy { it.order }.mapIndexed { index, sticker ->
        val documentUri = DocumentsContract.createDocument(
            resolver,
            treeUri,
            "image/webp",
            exportFileName(pack.name, index + 1)
        ) ?: throw IOException("Cannot create export document")
        resolver.openOutputStream(documentUri)?.use { output ->
            copyStickerToOutput(context, sticker, output)
        } ?: throw IOException("Cannot open export document")
        documentUri
    }
}

internal fun createPackZip(
    context: Context,
    pack: Pack,
    stickers: List<Sticker>,
    outputDirectory: File
): File {
    require(outputDirectory.exists() || outputDirectory.mkdirs())
    val zipFile = File(outputDirectory, "${sanitizedPackName(pack.name)}.zip")
    ZipOutputStream(zipFile.outputStream().buffered()).use { zip ->
        stickers.sortedBy { it.order }.forEachIndexed { index, sticker ->
            zip.putNextEntry(ZipEntry(exportFileName(pack.name, index + 1)))
            openStickerInput(context, sticker).use { input -> input.copyTo(zip) }
            zip.closeEntry()
        }
    }
    return zipFile
}

internal fun exportShareUri(context: Context, zipFile: File): Uri =
    FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        zipFile
    )

internal fun buildShareIntent(context: Context, zipFile: File): Intent {
    val uri = exportShareUri(context, zipFile)
    return Intent(Intent.ACTION_SEND).apply {
        type = "application/zip"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

internal fun copyStickerToOutput(
    context: Context,
    sticker: Sticker,
    output: OutputStream
) {
    openStickerInput(context, sticker).use { input -> input.copyTo(output) }
}

private fun openStickerInput(context: Context, sticker: Sticker): InputStream {
    if (sticker.filePath.startsWith("content://")) {
        return context.contentResolver.openInputStream(Uri.parse(sticker.filePath))
            ?: throw IOException("Cannot open sticker")
    }
    return File(sticker.filePath.removePrefix("file://")).inputStream()
}
