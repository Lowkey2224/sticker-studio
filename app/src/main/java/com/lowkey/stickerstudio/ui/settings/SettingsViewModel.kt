package com.lowkey.stickerstudio.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lowkey.stickerstudio.data.telegram.TelegramTokenStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SettingsUiState(
    val tokenConfigured: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false
)

class SettingsViewModel(
    private val tokenStore: TelegramTokenStore
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        SettingsUiState(tokenConfigured = tokenStore.readToken() != null)
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun saveToken(token: String): Boolean {
        val trimmed = token.trim()
        if (!trimmed.matches(TokenPattern)) {
            _uiState.value = _uiState.value.copy(
                message = "Ungültiges Bot-Token. Format: 123456:abcdef…",
                isError = true
            )
            return false
        }
        return try {
            tokenStore.saveToken(trimmed)
            _uiState.value = SettingsUiState(
                tokenConfigured = true,
                message = "Bot-Token verschlüsselt gespeichert."
            )
            true
        } catch (_: Exception) {
            _uiState.value = _uiState.value.copy(
                message = "Token konnte nicht sicher gespeichert werden.",
                isError = true
            )
            false
        }
    }

    fun clearToken() {
        try {
            tokenStore.clearToken()
            _uiState.value = SettingsUiState(message = "Bot-Token entfernt.")
        } catch (_: Exception) {
            _uiState.value = _uiState.value.copy(
                message = "Token konnte nicht entfernt werden.",
                isError = true
            )
        }
    }

    private companion object {
        val TokenPattern = Regex("\\d+:[A-Za-z0-9_-]{20,}")
    }
}

class SettingsViewModelFactory(
    private val tokenStore: TelegramTokenStore
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(SettingsViewModel::class.java))
        @Suppress("UNCHECKED_CAST")
        return SettingsViewModel(tokenStore) as T
    }
}
