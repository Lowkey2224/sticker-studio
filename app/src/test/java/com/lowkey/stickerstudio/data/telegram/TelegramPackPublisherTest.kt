package com.lowkey.stickerstudio.data.telegram

import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.data.Sticker
import com.lowkey.stickerstudio.data.StickerSpecs
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class TelegramPackPublisherTest {

    private val ownerUserId = 123456789L

    private class FakeApi : TelegramBotApi {
        val calls = mutableListOf<String>()
        val created = mutableListOf<CreatedSet>()
        val added = mutableListOf<TelegramStickerUpload>()
        val addedUserIds = mutableListOf<Long>()
        var bot = TelegramUser(42L, "test_bot")
        var createError: TelegramPublishException? = null
        var addError: TelegramPublishException? = null

        override suspend fun getMe(token: String): TelegramUser {
            calls += "getMe"
            return bot
        }

        override suspend fun createNewStickerSet(
            token: String,
            userId: Long,
            name: String,
            title: String,
            sticker: TelegramStickerUpload
        ) {
            calls += "create"
            createError?.let { throw it }
            created += CreatedSet(userId, name, title, sticker)
        }

        override suspend fun addStickerToSet(
            token: String,
            userId: Long,
            name: String,
            sticker: TelegramStickerUpload
        ) {
            calls += "add"
            addError?.let { throw it }
            added += sticker
            addedUserIds += userId
        }
    }

    private class FakeLoader : TelegramStickerDataLoader {
        val uploads = mutableMapOf<String, TelegramStickerUpload>()
        val failures = mutableMapOf<String, Exception>()

        override suspend fun load(sticker: Sticker): TelegramStickerUpload {
            failures[sticker.id]?.let { throw it }
            return uploads.getValue(sticker.id)
        }
    }

    private data class CreatedSet(
        val userId: Long,
        val name: String,
        val title: String,
        val sticker: TelegramStickerUpload
    )

    @Test
    fun publishCreatesSetWithFirstStickerThenAddsRestInOrder() = runTest {
        val api = FakeApi()
        val loader = FakeLoader()
        val first = sticker("s1", order = 0, emoji = "😀")
        val second = sticker("s2", order = 1, emoji = "🎉")
        loader.uploads[first.id] = upload("😀")
        loader.uploads[second.id] = upload("🎉")
        val progress = mutableListOf<TelegramPublishProgress>()

        val result = TelegramPackPublisher(api, loader).publishForTest(
            pack = pack("Meine Reisen"),
            stickers = listOf(second, first),
            token = "token",
            onProgress = { progress += it }
        )

        assertEquals(listOf("getMe", "create", "add"), api.calls)
        assertEquals("Meine_Reisen_by_test_bot", result.stickerSetName)
        assertEquals(
            "https://t.me/addstickers/Meine_Reisen_by_test_bot",
            result.link
        )
        assertEquals(ownerUserId, api.created.single().userId)
        assertEquals(listOf(ownerUserId), api.addedUserIds)
        assertEquals("Meine Reisen", api.created.single().title)
        assertEquals("😀", api.created.single().sticker.emoji)
        assertEquals(listOf("🎉"), api.added.map { it.emoji })
        assertEquals(
            listOf(TelegramPublishProgress(1, 2), TelegramPublishProgress(2, 2)),
            progress
        )
    }

    @Test
    fun publishValidatesTokenPackAndCountBeforeLoading() = runTest {
        val api = FakeApi()
        val loader = FakeLoader()
        val publisher = TelegramPackPublisher(api, loader)

        expectError(TelegramErrorKind.MISSING_TOKEN) {
            publisher.publishForTest(pack(), listOf(sticker("s1")), " ")
        }
        expectError(TelegramErrorKind.EMPTY_PACK) {
            publisher.publishForTest(pack(), emptyList(), "token")
        }
        expectError(TelegramErrorKind.PACK_LIMIT) {
            publisher.publishForTest(
                pack(),
                List(StickerSpecs.STATIC_PACK_MAX_STICKERS + 1) { sticker("s$it") },
                "token"
            )
        }
        expectError(TelegramErrorKind.INVALID_REQUEST) {
            publisher.publishForTest(pack(" "), listOf(sticker("s1")), "token")
        }
        assertTrue(api.calls.isEmpty())
        assertTrue(loader.uploads.isEmpty())
    }

    @Test
    fun publishRejectsInvalidStickerBeforeAnyApiCall() = runTest {
        val invalidUploads = listOf(
            upload(dataSize = 0),
            upload(dataSize = StickerSpecs.STATIC_MAX_BYTES + 1),
            upload(mimeType = "image/gif"),
            upload(width = 0),
            upload(width = 256, height = 256),
            upload(width = 1024, height = 512)
        )
        invalidUploads.forEachIndexed { index, invalid ->
            val api = FakeApi()
            val loader = FakeLoader()
            val sticker = sticker("s$index")
            loader.uploads[sticker.id] = invalid
            expectError(TelegramErrorKind.INVALID_STICKER) {
                TelegramPackPublisher(api, loader).publishForTest(
                    pack(),
                    listOf(sticker),
                    "token"
                )
            }
            assertTrue(api.calls.isEmpty())
        }

        val api = FakeApi()
        val loader = FakeLoader()
        val noEmoji = sticker("emoji", emoji = " ")
        loader.uploads[noEmoji.id] = upload()
        expectError(TelegramErrorKind.INVALID_STICKER) {
            TelegramPackPublisher(api, loader).publishForTest(pack(), listOf(noEmoji), "token")
        }
    }

    @Test
    fun publishMapsLoaderFailureAndPreservesApiErrors() = runTest {
        val loader = FakeApiLoader()
        val sticker = sticker("s1")
        loader.failures[sticker.id] = IOException("broken")
        val api = FakeApi()
        expectError(TelegramErrorKind.INVALID_STICKER) {
            TelegramPackPublisher(api, loader).publishForTest(pack(), listOf(sticker), "token")
        }

        val failingApi = FakeApi()
        val validLoader = FakeLoader()
        validLoader.uploads[sticker.id] = upload()
        validLoader.uploads["s2"] = upload("🎉")
        failingApi.addError = TelegramPublishException(
            TelegramErrorKind.RATE_LIMITED,
            "Too Many Requests",
            17
        )
        val error = expectError(TelegramErrorKind.RATE_LIMITED) {
            TelegramPackPublisher(failingApi, validLoader).publishForTest(
                pack(),
                listOf(sticker("s1", order = 0), sticker("s2", order = 1)),
                "token"
            )
        }
        assertEquals(17, error.retryAfterSeconds)
    }

    @Test
    fun publishTruncatesTitleAndMapsInvalidBotUsername() = runTest {
        val api = FakeApi()
        val loader = FakeLoader()
        val sticker = sticker("s1")
        loader.uploads[sticker.id] = upload()
        TelegramPackPublisher(api, loader).publishForTest(
            pack("x".repeat(80)),
            listOf(sticker),
            "token"
        )
        assertEquals(64, api.created.single().title.length)

        val invalidApi = FakeApi().apply { bot = TelegramUser(42L, "bad") }
        val validLoader = FakeLoader()
        validLoader.uploads[sticker.id] = upload()
        expectError(TelegramErrorKind.INVALID_REQUEST) {
            TelegramPackPublisher(invalidApi, validLoader).publishForTest(
                pack(),
                listOf(sticker),
                "token"
            )
        }
    }

    @Test
    fun stickerSetNamesAreNormalizedBoundedAndTelegramLinked() {
        assertEquals(
            "Arger_Spass_by_test_bot",
            telegramStickerSetName("  Ärger & Spaß  ", "test_bot")
        )
        val longName = telegramStickerSetName("a".repeat(100), "test_bot")
        assertEquals(64, longName.length)
        assertTrue(longName.endsWith("_by_test_bot"))
        assertEquals(
            "stickers_by_test_bot",
            telegramStickerSetName("🎉", "test_bot")
        )
        assertEquals(
            "https://t.me/addstickers/a_by_test_bot",
            telegramStickerLink("a_by_test_bot")
        )
        assertThrows(IllegalArgumentException::class.java) {
            telegramStickerSetName("pack", "bad")
        }
    }

    @Test
    fun userMessagesCoverPublishingErrors() {
        TelegramErrorKind.entries.forEach { kind ->
            val message = TelegramPublishException(kind, "detail", 9).userMessage()
            assertTrue(message.isNotBlank())
        }
        assertTrue(
            TelegramPublishException(
                TelegramErrorKind.RATE_LIMITED,
                "detail",
                9
            ).userMessage().contains("9")
        )
    }

    @Test
    fun publishRejectsMissingOwnerIdBeforeLoading() = runTest {
        val api = FakeApi()
        val publisher = TelegramPackPublisher(api, FakeLoader())

        expectError(TelegramErrorKind.MISSING_OWNER_ID) {
            publisher.publish(pack(), listOf(sticker("s1")), "token", 0L)
        }
        assertTrue(api.calls.isEmpty())
    }

    private suspend fun TelegramPackPublisher.publishForTest(
        pack: Pack,
        stickers: List<Sticker>,
        token: String,
        onProgress: (TelegramPublishProgress) -> Unit = {}
    ): TelegramPublishResult = publish(
        pack = pack,
        stickers = stickers,
        token = token,
        ownerUserId = ownerUserId,
        onProgress = onProgress
    )

    private suspend fun expectError(
        kind: TelegramErrorKind,
        block: suspend () -> Unit
    ): TelegramPublishException {
        val error = try {
            block()
            null
        } catch (error: TelegramPublishException) {
            error
        }
        assertNotNull(error)
        assertEquals(kind, error?.kind)
        return requireNotNull(error)
    }

    private class FakeApiLoader : TelegramStickerDataLoader {
        val failures = mutableMapOf<String, Exception>()

        override suspend fun load(sticker: Sticker): TelegramStickerUpload {
            failures[sticker.id]?.let { throw it }
            return upload()
        }
    }

    private fun pack(name: String = "Reisen") = Pack(
        id = "p1",
        name = name,
        emoji = "✈️",
        coverPath = null,
        createdAt = 1L
    )

    private fun sticker(
        id: String,
        order: Int = 0,
        emoji: String = "😀"
    ) = Sticker(id, "p1", "/tmp/$id.webp", emoji, order)

    private fun upload(
        emoji: String = "😀",
        dataSize: Int = 32,
        mimeType: String = "image/webp",
        width: Int = 512,
        height: Int = 256
    ) = TelegramStickerUpload(
        data = ByteArray(dataSize) { 1 },
        fileName = "sticker.webp",
        mimeType = mimeType,
        width = width,
        height = height,
        emoji = emoji
    )
}
