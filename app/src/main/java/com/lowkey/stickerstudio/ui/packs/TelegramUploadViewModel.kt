package com.lowkey.stickerstudio.ui.packs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.data.Sticker
import com.lowkey.stickerstudio.data.telegram.TelegramErrorKind
import com.lowkey.stickerstudio.data.telegram.TelegramPublishException
import com.lowkey.stickerstudio.data.telegram.TelegramPublishProgress
import com.lowkey.stickerstudio.data.telegram.TelegramPublishing
import com.lowkey.stickerstudio.data.telegram.TelegramTokenStore
import com.lowkey.stickerstudio.data.telegram.userMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TelegramUploadUiState(
    val inProgress: Boolean = false,
    val completed: Int = 0,
    val total: Int = 0,
    val link: String? = null,
    val error: String? = null
)

class TelegramUploadViewModel(
    private val publisher: TelegramPublishing,
    private val tokenStore: TelegramTokenStore
) : ViewModel() {
    private val _state = MutableStateFlow(TelegramUploadUiState())
    val state: StateFlow<TelegramUploadUiState> = _state.asStateFlow()

    fun publish(pack: Pack, stickers: List<Sticker>) {
        if (_state.value.inProgress) return
        _state.value = TelegramUploadUiState(
            inProgress = true,
            total = stickers.size
        )
        viewModelScope.launch {
            try {
                val token = tokenStore.readToken()
                if (token.isNullOrBlank()) {
                    throw TelegramPublishException(
                        TelegramErrorKind.MISSING_TOKEN,
                        "Bot-Token fehlt"
                    )
                }
                val ownerUserId = tokenStore.readOwnerUserId()
                if (ownerUserId == null || ownerUserId <= 0L) {
                    throw TelegramPublishException(
                        TelegramErrorKind.MISSING_OWNER_ID,
                        "Telegram-Nutzer-ID fehlt"
                    )
                }
                val result = publisher.publish(
                    pack = pack,
                    stickers = stickers,
                    token = token,
                    ownerUserId = ownerUserId,
                    onProgress = { progress -> onProgress(progress) }
                )
                _state.value = TelegramUploadUiState(
                    completed = stickers.size,
                    total = stickers.size,
                    link = result.link
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: TelegramPublishException) {
                _state.value = _state.value.copy(
                    inProgress = false,
                    error = error.userMessage()
                )
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    inProgress = false,
                    error = "Upload fehlgeschlagen. Bitte versuche es erneut."
                )
            }
        }
    }

    fun reset() {
        if (!_state.value.inProgress) {
            _state.value = TelegramUploadUiState()
        }
    }

    private fun onProgress(progress: TelegramPublishProgress) {
        _state.value = _state.value.copy(
            completed = progress.completed,
            total = progress.total
        )
    }
}

class TelegramUploadViewModelFactory(
    private val publisher: TelegramPublishing,
    private val tokenStore: TelegramTokenStore
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(TelegramUploadViewModel::class.java))
        @Suppress("UNCHECKED_CAST")
        return TelegramUploadViewModel(publisher, tokenStore) as T
    }
}
