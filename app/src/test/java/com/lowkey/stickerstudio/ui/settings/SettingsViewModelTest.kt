package com.lowkey.stickerstudio.ui.settings

import com.lowkey.stickerstudio.data.telegram.TelegramTokenStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsViewModelTest {

    private class FakeTokenStore(
        var token: String? = null,
        var ownerUserId: Long? = null
    ) : TelegramTokenStore {
        var fail = false

        override fun readToken(): String? = token

        override fun saveToken(token: String) {
            if (fail) throw IllegalStateException("storage")
            this.token = token
        }

        override fun clearToken() {
            if (fail) throw IllegalStateException("storage")
            token = null
        }

        override fun readOwnerUserId(): Long? = ownerUserId

        override fun saveOwnerUserId(userId: Long) {
            if (fail) throw IllegalStateException("storage")
            ownerUserId = userId
        }

        override fun clearOwnerUserId() {
            if (fail) throw IllegalStateException("storage")
            ownerUserId = null
        }
    }

    @Test
    fun validTokenIsTrimmedSavedAndNeverExposedInUiState() {
        val store = FakeTokenStore()
        val viewModel = SettingsViewModel(store)
        val token = "123456" + ":" + "abcdefghijklmnopqrst"

        assertTrue(viewModel.saveToken("  $token  "))

        assertEquals(token, store.token)
        assertTrue(viewModel.uiState.value.tokenConfigured)
        assertFalse(viewModel.uiState.value.isError)
        assertFalse(viewModel.uiState.value.toString().contains(token))
    }

    @Test
    fun invalidTokenIsRejectedWithoutChangingStoredValue() {
        val store = FakeTokenStore("existing")
        val viewModel = SettingsViewModel(store)

        assertFalse(viewModel.saveToken("not-a-token"))

        assertEquals("existing", store.token)
        assertTrue(viewModel.uiState.value.tokenConfigured)
        assertTrue(viewModel.uiState.value.isError)
    }

    @Test
    fun clearTokenUpdatesConfigurationAndStorageFailuresAreShown() {
        val store = FakeTokenStore("existing")
        val viewModel = SettingsViewModel(store)
        assertEquals(true, viewModel.uiState.value.tokenConfigured)

        viewModel.clearToken()
        assertNull(store.token)
        assertFalse(viewModel.uiState.value.tokenConfigured)

        store.fail = true
        assertFalse(viewModel.saveToken("123456" + ":" + "abcdefghijklmnopqrst"))
        assertTrue(viewModel.uiState.value.isError)
        viewModel.clearToken()
        assertTrue(viewModel.uiState.value.isError)
    }

    @Test
    fun ownerIdIsValidatedSavedAndClearedIndependently() {
        val store = FakeTokenStore(ownerUserId = 42L)
        val viewModel = SettingsViewModel(store)
        assertTrue(viewModel.uiState.value.ownerUserIdConfigured)

        assertFalse(viewModel.saveOwnerUserId("not-a-number"))
        assertFalse(viewModel.saveOwnerUserId("-42"))
        assertTrue(viewModel.saveOwnerUserId(" 123456789 "))

        assertEquals(123456789L, store.ownerUserId)
        assertTrue(viewModel.uiState.value.ownerUserIdConfigured)
        assertFalse(viewModel.uiState.value.toString().contains("123456789"))

        viewModel.clearToken()
        assertTrue(viewModel.uiState.value.ownerUserIdConfigured)
        viewModel.clearOwnerUserId()
        assertNull(store.ownerUserId)
        assertFalse(viewModel.uiState.value.ownerUserIdConfigured)
    }

    @Test
    fun ownerIdStorageFailuresAreShown() {
        val store = FakeTokenStore().apply { fail = true }
        val viewModel = SettingsViewModel(store)

        assertFalse(viewModel.saveOwnerUserId("123456789"))
        assertTrue(viewModel.uiState.value.isError)
        viewModel.clearOwnerUserId()
        assertTrue(viewModel.uiState.value.isError)
    }
}
