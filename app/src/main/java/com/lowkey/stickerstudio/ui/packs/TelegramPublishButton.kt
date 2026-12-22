package com.lowkey.stickerstudio.ui.packs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.lowkey.stickerstudio.data.Sticker

@Composable
fun TelegramPublishButton(
    stickers: List<Sticker>,
    state: TelegramUploadUiState,
    modifier: Modifier = Modifier,
    onPublish: () -> Unit = {}
) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onPublish,
            enabled = stickers.isNotEmpty() && !state.inProgress,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(TelegramPublishTestTag)
        ) {
            Text(
                if (state.inProgress) {
                    "Wird zu Telegram hochgeladen…"
                } else {
                    "📤 Nach Telegram hochladen"
                }
            )
        }
        if (state.inProgress) {
            LinearProgressIndicator(
                progress = {
                    if (state.total == 0) {
                        0f
                    } else {
                        state.completed.toFloat() / state.total.toFloat()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(TelegramProgressTestTag)
            )
            Text(
                text = "${state.completed} von ${state.total} Sticker hochgeladen",
                modifier = Modifier.testTag(TelegramProgressTextTestTag)
            )
        }
        state.error?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag(TelegramErrorTestTag)
            )
        }
        state.link?.let { link ->
            Text(
                text = "Telegram-Paket: $link",
                modifier = Modifier.testTag(TelegramLinkTestTag)
            )
            TextButton(
                onClick = { uriHandler.openUri(link) },
                modifier = Modifier.testTag(TelegramOpenLinkTestTag)
            ) {
                Text("Paket in Telegram öffnen")
            }
        }
    }
}

internal const val TelegramPublishTestTag = "telegramPublish"
internal const val TelegramProgressTestTag = "telegramProgress"
internal const val TelegramProgressTextTestTag = "telegramProgressText"
internal const val TelegramErrorTestTag = "telegramError"
internal const val TelegramLinkTestTag = "telegramLink"
internal const val TelegramOpenLinkTestTag = "telegramOpenLink"
