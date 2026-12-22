package com.lowkey.stickerstudio.data.telegram

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EncryptedTelegramTokenStoreTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun ownerUserIdRoundTripAndClearAreIndependentFromToken() {
        val store = EncryptedTelegramTokenStore(context)
        store.clearOwnerUserId()
        assertNull(store.readOwnerUserId())

        store.saveOwnerUserId(123456789L)
        assertEquals(123456789L, store.readOwnerUserId())

        store.clearToken()
        assertEquals(123456789L, store.readOwnerUserId())
        store.clearOwnerUserId()
        assertNull(store.readOwnerUserId())
    }

    @Test
    fun tokenRoundTripAndClearUseEncryptedStore() {
        val store = EncryptedTelegramTokenStore(context)
        store.clearToken()
        assertNull(store.readToken())

        store.saveToken("encrypted-test-value")
        assertEquals("encrypted-test-value", store.readToken())

        store.clearToken()
        assertNull(store.readToken())
    }
}
