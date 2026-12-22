package com.lowkey.stickerstudio.data.telegram

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class TelegramUser(
    val id: Long,
    val username: String
)

data class TelegramStickerUpload(
    val data: ByteArray,
    val fileName: String,
    val mimeType: String,
    val width: Int,
    val height: Int,
    val emoji: String
)

data class TelegramFilePart(
    val fieldName: String,
    val fileName: String,
    val mimeType: String,
    val data: ByteArray
)

data class TelegramHttpResponse(
    val statusCode: Int,
    val body: String
)

fun interface TelegramTransport {
    fun post(
        url: String,
        fields: Map<String, String>,
        files: List<TelegramFilePart>
    ): TelegramHttpResponse
}

interface TelegramBotApi {
    suspend fun getMe(token: String): TelegramUser

    suspend fun createNewStickerSet(
        token: String,
        userId: Long,
        name: String,
        title: String,
        sticker: TelegramStickerUpload
    )

    suspend fun addStickerToSet(
        token: String,
        userId: Long,
        name: String,
        sticker: TelegramStickerUpload
    )
}

class HttpTelegramBotApi(
    private val transport: TelegramTransport = HttpTelegramTransport(),
    private val apiBaseUrl: String = "https://api.telegram.org"
) : TelegramBotApi {
    override suspend fun getMe(token: String): TelegramUser = withContext(Dispatchers.IO) {
        try {
            val result = execute("getMe", token, emptyMap(), emptyList())
                .getJSONObject("result")
            TelegramUser(
                id = result.getLong("id"),
                username = result.getString("username")
            )
        } catch (_: JSONException) {
            throw TelegramPublishException(
                TelegramErrorKind.API_ERROR,
                "Ungültige Antwort von Telegram"
            )
        }
    }

    override suspend fun createNewStickerSet(
        token: String,
        userId: Long,
        name: String,
        title: String,
        sticker: TelegramStickerUpload
    ) = withContext(Dispatchers.IO) {
        val inputSticker = inputStickerJson(sticker)
        execute(
            method = "createNewStickerSet",
            token = token,
            fields = mapOf(
                "user_id" to userId.toString(),
                "name" to name,
                "title" to title,
                "sticker_format" to "static",
                "stickers" to JSONArray().put(inputSticker).toString()
            ),
            files = listOf(stickerFilePart(sticker))
        )
        Unit
    }

    override suspend fun addStickerToSet(
        token: String,
        userId: Long,
        name: String,
        sticker: TelegramStickerUpload
    ) = withContext(Dispatchers.IO) {
        execute(
            method = "addStickerToSet",
            token = token,
            fields = mapOf(
                "user_id" to userId.toString(),
                "name" to name,
                "sticker" to inputStickerJson(sticker).toString()
            ),
            files = listOf(stickerFilePart(sticker))
        )
        Unit
    }

    private fun execute(
        method: String,
        token: String,
        fields: Map<String, String>,
        files: List<TelegramFilePart>
    ): JSONObject {
        val response = try {
            transport.post("$apiBaseUrl/bot$token/$method", fields, files)
        } catch (_: IOException) {
            throw TelegramPublishException(
                TelegramErrorKind.OFFLINE,
                "Telegram ist nicht erreichbar"
            )
        }
        val root = try {
            JSONObject(response.body)
        } catch (_: JSONException) {
            throw TelegramPublishException(
                TelegramErrorKind.API_ERROR,
                "Ungültige Antwort von Telegram"
            )
        }
        if (!root.optBoolean("ok", false) || response.statusCode !in 200..299) {
            throw responseError(response.statusCode, root)
        }
        return root
    }

    private fun responseError(statusCode: Int, root: JSONObject): TelegramPublishException {
        val code = root.optInt("error_code", statusCode)
        val description = root.optString(
            "description",
            "Telegram-Anfrage fehlgeschlagen"
        )
        val normalized = description.lowercase()
        val retryAfter = root.optJSONObject("parameters")
            ?.optInt("retry_after")
            ?.takeIf { it > 0 }
        val kind = when {
            code == 429 -> TelegramErrorKind.RATE_LIMITED
            normalized.contains("user_is_bot") -> TelegramErrorKind.MISSING_OWNER_ID
            normalized.contains("name") &&
                (normalized.contains("occup") || normalized.contains("already")) ->
                TelegramErrorKind.NAME_COLLISION
            normalized.contains("sticker") &&
                (normalized.contains("limit") || normalized.contains("too many") ||
                    normalized.contains("full") || normalized.contains("too long")) ->
                TelegramErrorKind.PACK_LIMIT
            code == 401 || code == 404 -> TelegramErrorKind.INVALID_TOKEN
            code == 400 -> TelegramErrorKind.INVALID_REQUEST
            else -> TelegramErrorKind.API_ERROR
        }
        return TelegramPublishException(kind, description, retryAfter)
    }

    private fun inputStickerJson(sticker: TelegramStickerUpload): JSONObject = JSONObject()
        .put("sticker", "attach://sticker")
        .put("format", "static")
        .put("emoji_list", JSONArray().put(sticker.emoji))

    private fun stickerFilePart(sticker: TelegramStickerUpload) = TelegramFilePart(
        fieldName = "sticker",
        fileName = sticker.fileName,
        mimeType = sticker.mimeType,
        data = sticker.data
    )
}

class HttpTelegramTransport : TelegramTransport {
    override fun post(
        url: String,
        fields: Map<String, String>,
        files: List<TelegramFilePart>
    ): TelegramHttpResponse {
        val boundary = "----StickerStudio${UUID.randomUUID()}"
        val body = multipartBody(boundary, fields, files)
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.useCaches = false
            connection.connectTimeout = 30_000
            connection.readTimeout = 60_000
            connection.setFixedLengthStreamingMode(body.size)
            connection.setRequestProperty(
                "Content-Type",
                "multipart/form-data; boundary=$boundary"
            )
            connection.outputStream.use { it.write(body) }
            val status = connection.responseCode
            val stream = if (status in 200..399) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val responseBody = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            return TelegramHttpResponse(status, responseBody)
        } finally {
            connection.disconnect()
        }
    }

    internal fun multipartBody(
        boundary: String,
        fields: Map<String, String>,
        files: List<TelegramFilePart>
    ): ByteArray {
        val output = ByteArrayOutputStream()
        fields.forEach { (name, value) ->
            output.writeText("--$boundary\r\n")
            output.writeText(
                "Content-Disposition: form-data; name=\"${escape(name)}\"\r\n\r\n"
            )
            output.writeText(value)
            output.writeText("\r\n")
        }
        files.forEach { file ->
            output.writeText("--$boundary\r\n")
            output.writeText(
                "Content-Disposition: form-data; name=\"${escape(file.fieldName)}\"; " +
                    "filename=\"${escape(file.fileName)}\"\r\n"
            )
            output.writeText("Content-Type: ${file.mimeType}\r\n\r\n")
            output.write(file.data)
            output.writeText("\r\n")
        }
        output.writeText("--$boundary--\r\n")
        return output.toByteArray()
    }

    private fun ByteArrayOutputStream.writeText(value: String) {
        write(value.toByteArray(Charsets.UTF_8))
    }

    private fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\r", "_")
        .replace("\n", "_")
}
