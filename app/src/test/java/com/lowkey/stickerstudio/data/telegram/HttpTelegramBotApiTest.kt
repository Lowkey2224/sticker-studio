package com.lowkey.stickerstudio.data.telegram

import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HttpTelegramBotApiTest {

    private class FakeTransport : TelegramTransport {
        val requests = mutableListOf<Request>()
        var handler: (String) -> TelegramHttpResponse = { url ->
            if (url.endsWith("/getMe")) {
                TelegramHttpResponse(
                    200,
                    "{\"ok\":true,\"result\":{\"id\":42,\"username\":\"test_bot\"}}"
                )
            } else {
                TelegramHttpResponse(200, "{\"ok\":true,\"result\":true}")
            }
        }

        override fun post(
            url: String,
            fields: Map<String, String>,
            files: List<TelegramFilePart>
        ): TelegramHttpResponse {
            requests += Request(url, fields, files)
            return handler(url)
        }
    }

    private data class Request(
        val url: String,
        val fields: Map<String, String>,
        val files: List<TelegramFilePart>
    )

    @Test
    fun botMethodsSendDocumentedFieldsAndAttachedSticker() = runTest {
        val transport = FakeTransport()
        val api = HttpTelegramBotApi(transport, "https://example.test")
        val sticker = upload()

        val user = api.getMe("fake-token")
        api.createNewStickerSet(
            "fake-token",
            user.id,
            "pack_by_test_bot",
            "Pack",
            sticker
        )
        api.addStickerToSet("fake-token", user.id, "pack_by_test_bot", sticker)

        assertEquals(TelegramUser(42L, "test_bot"), user)
        assertEquals(3, transport.requests.size)
        assertTrue(transport.requests[0].url.endsWith("/botfake-token/getMe"))
        val create = transport.requests[1]
        assertTrue(create.url.endsWith("/createNewStickerSet"))
        assertEquals("42", create.fields["user_id"])
        assertEquals("pack_by_test_bot", create.fields["name"])
        assertEquals("Pack", create.fields["title"])
        assertEquals("static", create.fields["sticker_format"])
        val input = JSONArray(create.fields.getValue("stickers")).getJSONObject(0)
        assertEquals("attach://sticker", input.getString("sticker"))
        assertEquals("static", input.getString("format"))
        assertEquals("😀", input.getJSONArray("emoji_list").getString(0))
        assertEquals("sticker", create.files.single().fieldName)
        assertArrayEquals(sticker.data, create.files.single().data)

        val add = transport.requests[2]
        assertTrue(add.url.endsWith("/addStickerToSet"))
        assertEquals(
            "😀",
            JSONObject(add.fields.getValue("sticker"))
                .getJSONArray("emoji_list")
                .getString(0)
        )
    }

    @Test
    fun telegramErrorsMapToSpecificPublishingFailures() = runTest {
        assertError(
            TelegramHttpResponse(
                429,
                "{\"ok\":false,\"error_code\":429,\"description\":\"Too Many Requests\"," +
                    "\"parameters\":{\"retry_after\":12}}"
            ),
            TelegramErrorKind.RATE_LIMITED,
            12
        )
        assertError(
            TelegramHttpResponse(
                400,
                "{\"ok\":false,\"error_code\":400," +
                    "\"description\":\"Bad Request: sticker set name is already occupied\"}"
            ),
            TelegramErrorKind.NAME_COLLISION
        )
        assertError(
            TelegramHttpResponse(
                400,
                "{\"ok\":false,\"error_code\":400," +
                    "\"description\":\"Bad Request: sticker set is full\"}"
            ),
            TelegramErrorKind.PACK_LIMIT
        )
        assertError(
            TelegramHttpResponse(
                400,
                "{\"ok\":false,\"error_code\":400," +
                    "\"description\":\"Bad Request: USER_IS_BOT\"}"
            ),
            TelegramErrorKind.MISSING_OWNER_ID
        )
        assertError(
            TelegramHttpResponse(
                401,
                "{\"ok\":false,\"error_code\":401,\"description\":\"Unauthorized\"}"
            ),
            TelegramErrorKind.INVALID_TOKEN
        )
        assertError(
            TelegramHttpResponse(
                400,
                "{\"ok\":false,\"error_code\":400,\"description\":\"Bad Request: invalid\"}"
            ),
            TelegramErrorKind.INVALID_REQUEST
        )
        assertError(
            TelegramHttpResponse(
                500,
                "{\"ok\":false,\"error_code\":500,\"description\":\"Internal\"}"
            ),
            TelegramErrorKind.API_ERROR
        )
    }

    @Test
    fun offlineAndMalformedResponsesAreMapped() = runTest {
        val offline = FakeTransport().apply {
            handler = { throw IOException("network") }
        }
        val offlineError = expectError {
            HttpTelegramBotApi(offline).getMe("fake-token")
        }
        assertEquals(TelegramErrorKind.OFFLINE, offlineError.kind)

        val malformed = FakeTransport().apply {
            handler = { TelegramHttpResponse(200, "not-json") }
        }
        assertEquals(
            TelegramErrorKind.API_ERROR,
            expectError { HttpTelegramBotApi(malformed).getMe("fake-token") }.kind
        )

        val missingResult = FakeTransport().apply {
            handler = { TelegramHttpResponse(200, "{\"ok\":true}") }
        }
        assertEquals(
            TelegramErrorKind.API_ERROR,
            expectError { HttpTelegramBotApi(missingResult).getMe("fake-token") }.kind
        )
    }

    @Test
    fun multipartBodyContainsFieldsFilesAndClosingBoundary() {
        val transport = HttpTelegramTransport()
        val body = transport.multipartBody(
            "boundary",
            mapOf("title" to "Pack"),
            listOf(
                TelegramFilePart(
                    fieldName = "sticker",
                    fileName = "stick\"er.webp",
                    mimeType = "image/webp",
                    data = byteArrayOf(1, 2, 3)
                )
            )
        )
        val text = String(body, Charsets.ISO_8859_1)

        assertTrue(text.contains("name=\"title\""))
        assertTrue(text.contains("Pack"))
        assertTrue(text.contains("filename=\"stick\\\"er.webp\""))
        assertTrue(text.contains("Content-Type: image/webp"))
        assertTrue(text.contains("\u0001\u0002\u0003"))
        assertTrue(text.endsWith("--boundary--\r\n"))
    }

    private suspend fun assertError(
        response: TelegramHttpResponse,
        kind: TelegramErrorKind,
        retryAfter: Int? = null
    ) {
        val transport = FakeTransport().apply { handler = { response } }
        val error = expectError { HttpTelegramBotApi(transport).getMe("fake-token") }
        assertEquals(kind, error.kind)
        assertEquals(retryAfter, error.retryAfterSeconds)
    }

    private suspend fun expectError(
        block: suspend () -> Unit
    ): TelegramPublishException {
        val error = try {
            block()
            null
        } catch (error: TelegramPublishException) {
            error
        }
        assertNotNull(error)
        return requireNotNull(error)
    }

    private fun upload() = TelegramStickerUpload(
        data = byteArrayOf(1, 2, 3),
        fileName = "sticker.webp",
        mimeType = "image/webp",
        width = 512,
        height = 512,
        emoji = "😀"
    )
}
