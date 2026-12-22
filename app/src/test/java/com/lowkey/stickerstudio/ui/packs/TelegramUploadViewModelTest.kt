package com.lowkey.stickerstudio.ui.packs

import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.data.Sticker
import com.lowkey.stickerstudio.data.telegram.TelegramErrorKind
import com.lowkey.stickerstudio.data.telegram.TelegramPublishException
import com.lowkey.stickerstudio.data.telegram.TelegramPublishProgress
import com.lowkey.stickerstudio.data.telegram.TelegramPublishResult
import com.lowkey.stickerstudio.data.telegram.TelegramPublishing
import com.lowkey.stickerstudio.data.telegram.TelegramTokenStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TelegramUploadViewModelTest {

    private lateinit var dispatcher: TestDispatcher

    @Before
    fun setUp() {
        dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakePublisher : TelegramPublishing {
        var calls = 0
        var receivedToken: String? = null
        var receivedOwnerUserId: Long? = null
        var error: Exception? = null

        override suspend fun publish(
            pack: Pack,
            stickers: List<Sticker>,
            token: String,
            ownerUserId: Long,
            onProgress: (TelegramPublishProgress) -> Unit
        ): TelegramPublishResult {
            calls++
            receivedToken = token
            receivedOwnerUserId = ownerUserId
            onProgress(TelegramPublishProgress(1, stickers.size))
            error?.let { throw it }
            onProgress(TelegramPublishProgress(stickers.size, stickers.size))
            return TelegramPublishResult(
                "pack_by_test_bot",
                "https://t.me/addstickers/pack_by_test_bot"
            )
        }
    }

    private class FakeTokenStore(
        var token: String?,
        var ownerUserId: Long? = 123456789L
    ) : TelegramTokenStore {
        override fun readToken(): String? = token
        override fun saveToken(token: String) {
            this.token = token
        }
        override fun clearToken() {
            token = null
        }
        override fun readOwnerUserId(): Long? = ownerUserId
        override fun saveOwnerUserId(userId: Long) {
            ownerUserId = userId
        }
        override fun clearOwnerUserId() {
            ownerUserId = null
        }
    }

    @Test
    fun successfulPublishExposesProgressAndRealResultLink() = runTest(dispatcher) {
        val publisher = FakePublisher()
        val viewModel = TelegramUploadViewModel(publisher, FakeTokenStore("token"))

        viewModel.publish(pack(), stickers())

        assertEquals(1, publisher.calls)
        assertEquals("token", publisher.receivedToken)
        assertEquals(123456789L, publisher.receivedOwnerUserId)
        assertEquals(
            TelegramUploadUiState(
                completed = 2,
                total = 2,
                link = "https://t.me/addstickers/pack_by_test_bot"
            ),
            viewModel.state.value
        )

        viewModel.reset()
        assertEquals(TelegramUploadUiState(), viewModel.state.value)
    }

    @Test
    fun missingTokenShowsSettingsErrorWithoutCallingPublisher() = runTest(dispatcher) {
        val publisher = FakePublisher()
        val viewModel = TelegramUploadViewModel(publisher, FakeTokenStore(null))

        viewModel.publish(pack(), stickers())

        assertEquals(0, publisher.calls)
        assertFalse(viewModel.state.value.inProgress)
        assertTrue(viewModel.state.value.error!!.contains("Einstellungen"))
        assertNull(viewModel.state.value.link)
    }

    @Test
    fun missingOwnerIdShowsSettingsErrorWithoutCallingPublisher() = runTest(dispatcher) {
        val publisher = FakePublisher()
        val viewModel = TelegramUploadViewModel(
            publisher,
            FakeTokenStore("token", ownerUserId = null)
        )

        viewModel.publish(pack(), stickers())

        assertEquals(0, publisher.calls)
        assertFalse(viewModel.state.value.inProgress)
        assertTrue(viewModel.state.value.error!!.contains("Nutzer-ID"))
        assertNull(viewModel.state.value.link)
    }

    @Test
    fun publishErrorsAreMappedAndResetOnlyWhenIdle() = runTest(dispatcher) {
        val publisher = FakePublisher().apply {
            error = TelegramPublishException(
                TelegramErrorKind.RATE_LIMITED,
                "Too Many Requests",
                8
            )
        }
        val viewModel = TelegramUploadViewModel(publisher, FakeTokenStore("token"))

        viewModel.publish(pack(), stickers())
        assertFalse(viewModel.state.value.inProgress)
        assertTrue(viewModel.state.value.error!!.contains("8"))

        publisher.error = IllegalStateException("broken")
        viewModel.publish(pack(), stickers())
        assertEquals(
            "Upload fehlgeschlagen. Bitte versuche es erneut.",
            viewModel.state.value.error
        )
    }

    @Test
    fun factoryCreatesUploadViewModel() {
        val viewModel = TelegramUploadViewModelFactory(
            FakePublisher(),
            FakeTokenStore(null)
        ).create(TelegramUploadViewModel::class.java)
        assertTrue(viewModel is TelegramUploadViewModel)
    }

    private fun pack() = Pack("p1", "Pack", "😀", null, 1L)

    private fun stickers() = listOf(
        Sticker("s1", "p1", "/tmp/s1.webp", "😀", 0),
        Sticker("s2", "p1", "/tmp/s2.webp", "🎉", 1)
    )
}
