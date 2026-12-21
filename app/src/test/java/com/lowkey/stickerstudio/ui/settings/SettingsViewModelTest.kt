package com.lowkey.stickerstudio.ui.settings

import com.lowkey.stickerstudio.data.telegram.TelegramTokenStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsViewModelTest {

    private class FakeTokenStore(var token: String? = null) : TelegramTokenStore {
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
}
