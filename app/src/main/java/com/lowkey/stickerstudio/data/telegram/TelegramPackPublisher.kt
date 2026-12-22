package com.lowkey.stickerstudio.data.telegram

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.data.Sticker
import com.lowkey.stickerstudio.data.StickerSpecs
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.text.Normalizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class TelegramErrorKind {
    MISSING_TOKEN,
    MISSING_OWNER_ID,
    EMPTY_PACK,
    INVALID_STICKER,
    PACK_LIMIT,
    OFFLINE,
    RATE_LIMITED,
    NAME_COLLISION,
    INVALID_TOKEN,
    INVALID_REQUEST,
    API_ERROR
}

class TelegramPublishException(
    val kind: TelegramErrorKind,
    val detail: String,
    val retryAfterSeconds: Int? = null
) : Exception(detail)

data class TelegramPublishProgress(
    val completed: Int,
    val total: Int
)

data class TelegramPublishResult(
    val stickerSetName: String,
    val link: String
)

interface TelegramPublishing {
    suspend fun publish(
        pack: Pack,
        stickers: List<Sticker>,
        token: String,
        ownerUserId: Long,
        onProgress: (TelegramPublishProgress) -> Unit = {}
    ): TelegramPublishResult
}

interface TelegramStickerDataLoader {
    suspend fun load(sticker: Sticker): TelegramStickerUpload
}

class TelegramPackPublisher(
    private val api: TelegramBotApi,
    private val loader: TelegramStickerDataLoader
) : TelegramPublishing {
    override suspend fun publish(
        pack: Pack,
        stickers: List<Sticker>,
        token: String,
        ownerUserId: Long,
        onProgress: (TelegramPublishProgress) -> Unit
    ): TelegramPublishResult {
        if (token.isBlank()) {
            throw TelegramPublishException(
                TelegramErrorKind.MISSING_TOKEN,
                "Bot-Token fehlt"
            )
        }
        if (ownerUserId <= 0L) {
            throw TelegramPublishException(
                TelegramErrorKind.MISSING_OWNER_ID,
                "Telegram-Nutzer-ID fehlt"
            )
        }
        if (stickers.isEmpty()) {
            throw TelegramPublishException(TelegramErrorKind.EMPTY_PACK, "Paket ist leer")
        }
        if (stickers.size > StickerSpecs.STATIC_PACK_MAX_STICKERS) {
            throw TelegramPublishException(
                TelegramErrorKind.PACK_LIMIT,
                "Ein statisches Paket darf höchstens " +
                    "${StickerSpecs.STATIC_PACK_MAX_STICKERS} Sticker enthalten"
            )
        }
        if (pack.name.isBlank()) {
            throw TelegramPublishException(
                TelegramErrorKind.INVALID_REQUEST,
                "Pakettitel fehlt"
            )
        }

        val ordered = stickers.sortedBy { it.order }
        val uploads = ordered.mapIndexed { index, sticker ->
            loadAndValidate(sticker, index)
        }
        val bot = api.getMe(token)
        val setName = try {
            telegramStickerSetName(pack.name, bot.username)
        } catch (_: IllegalArgumentException) {
            throw TelegramPublishException(
                TelegramErrorKind.INVALID_REQUEST,
                "Der Bot-Benutzername ist ungültig"
            )
        }
        val title = pack.name.trim().take(MaxTitleLength)

        api.createNewStickerSet(token, ownerUserId, setName, title, uploads.first())
        onProgress(TelegramPublishProgress(1, uploads.size))
        uploads.drop(1).forEachIndexed { index, sticker ->
            api.addStickerToSet(token, ownerUserId, setName, sticker)
            onProgress(TelegramPublishProgress(index + 2, uploads.size))
        }
        return TelegramPublishResult(setName, telegramStickerLink(setName))
    }

    private suspend fun loadAndValidate(
        sticker: Sticker,
        index: Int
    ): TelegramStickerUpload {
        if (sticker.emoji.isBlank()) {
            throw invalidSticker(index, "Emoji fehlt")
        }
        val upload = try {
            loader.load(sticker)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            throw invalidSticker(index, "Datei konnte nicht gelesen werden")
        }
        val format = upload.mimeType.substringAfter('/').uppercase()
        when {
            upload.data.isEmpty() -> throw invalidSticker(index, "Datei ist leer")
            upload.data.size > StickerSpecs.STATIC_MAX_BYTES ->
                throw invalidSticker(index, "Datei ist größer als 512 KB")
            format !in StickerSpecs.STATIC.formats ->
                throw invalidSticker(index, "Nur PNG und WEBP werden unterstützt")
            upload.width <= 0 || upload.height <= 0 ->
                throw invalidSticker(index, "Bildabmessungen sind ungültig")
            maxOf(upload.width, upload.height) != StickerSpecs.TARGET_EDGE_PX ||
                minOf(upload.width, upload.height) > StickerSpecs.TARGET_EDGE_PX ->
                throw invalidSticker(
                    index,
                    "Die längste Bildseite muss genau 512 px sein"
                )
        }
        return upload.copy(
            fileName = upload.fileName.ifBlank { "sticker.webp" },
            emoji = sticker.emoji.trim()
        )
    }

    private fun invalidSticker(index: Int, reason: String) = TelegramPublishException(
        TelegramErrorKind.INVALID_STICKER,
        "Sticker ${index + 1}: $reason"
    )

    private companion object {
        const val MaxTitleLength = 64
    }
}

class AndroidStickerDataLoader(
    private val context: Context
) : TelegramStickerDataLoader {
    override suspend fun load(sticker: Sticker): TelegramStickerUpload =
        withContext(Dispatchers.IO) {
            val data = openSticker(sticker).use { input -> readCapped(input) }
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(data, 0, data.size, options)
            TelegramStickerUpload(
                data = data,
                fileName = "sticker.${if (isPng(data)) "png" else "webp"}",
                mimeType = when {
                    isPng(data) -> "image/png"
                    isWebp(data) -> "image/webp"
                    else -> "application/octet-stream"
                },
                width = options.outWidth,
                height = options.outHeight,
                emoji = sticker.emoji.trim()
            )
        }

    private fun openSticker(sticker: Sticker): InputStream {
        if (sticker.filePath.startsWith("content://")) {
            return context.contentResolver.openInputStream(Uri.parse(sticker.filePath))
                ?: throw IOException("Cannot open sticker")
        }
        return File(sticker.filePath.removePrefix("file://")).inputStream()
    }

    private fun readCapped(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (output.size() <= StickerSpecs.STATIC_MAX_BYTES) {
            val count = input.read(buffer)
            if (count < 0) break
            val remaining = StickerSpecs.STATIC_MAX_BYTES + 1 - output.size()
            output.write(buffer, 0, minOf(count, remaining))
            if (output.size() > StickerSpecs.STATIC_MAX_BYTES) break
        }
        return output.toByteArray()
    }

    private fun isPng(data: ByteArray): Boolean =
        data.size >= 8 && data.copyOfRange(0, 8).contentEquals(
            byteArrayOf(
                0x89.toByte(), 0x50, 0x4e, 0x47,
                0x0d, 0x0a, 0x1a, 0x0a
            )
        )

    private fun isWebp(data: ByteArray): Boolean =
        data.size >= 12 &&
            data.copyOfRange(0, 4).contentEquals(byteArrayOf(0x52, 0x49, 0x46, 0x46)) &&
            data.copyOfRange(8, 12).contentEquals(byteArrayOf(0x57, 0x45, 0x42, 0x50))
}

internal fun telegramStickerSetName(packName: String, botUsername: String): String {
    require(botUsername.matches(Regex("[A-Za-z0-9_]{5,32}"))) {
        "Invalid bot username"
    }
    val suffix = "_by_$botUsername"
    val maxBaseLength = MaxSetNameLength - suffix.length
    require(maxBaseLength > 0) { "Bot username is too long" }
    val normalized = Normalizer.normalize(packName.trim(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .replace(Regex("[^A-Za-z0-9_]+"), "_")
        .trim('_')
        .ifBlank { "stickers" }
    val base = normalized.take(maxBaseLength).trimEnd('_').ifBlank { "stickers" }
    return base + suffix
}

internal fun telegramStickerLink(setName: String): String =
    "https://t.me/addstickers/$setName"

fun TelegramPublishException.userMessage(): String = when (kind) {
    TelegramErrorKind.MISSING_TOKEN ->
        "Bitte hinterlege zuerst ein Bot-Token in den Einstellungen."
    TelegramErrorKind.MISSING_OWNER_ID ->
        "Bitte hinterlege zuerst deine numerische Telegram-Nutzer-ID in den Einstellungen."
    TelegramErrorKind.EMPTY_PACK -> "Füge dem Paket zuerst Sticker hinzu."
    TelegramErrorKind.INVALID_STICKER, TelegramErrorKind.INVALID_REQUEST -> detail
    TelegramErrorKind.PACK_LIMIT -> "Telegram-Limit erreicht: $detail"
    TelegramErrorKind.OFFLINE ->
        "Keine Netzwerkverbindung. Prüfe dein Netz und versuche es erneut."
    TelegramErrorKind.RATE_LIMITED -> {
        val wait = retryAfterSeconds?.let { " Warte $it Sekunden." }.orEmpty()
        "Telegram hat zu viele Anfragen erhalten.$wait"
    }
    TelegramErrorKind.NAME_COLLISION ->
        "Der Telegram-Paketname ist bereits vergeben. Ändere den Paketnamen."
    TelegramErrorKind.INVALID_TOKEN ->
        "Das Bot-Token wurde von Telegram abgelehnt."
    TelegramErrorKind.API_ERROR -> "Telegram-Fehler: $detail"
}

private const val MaxSetNameLength = 64
