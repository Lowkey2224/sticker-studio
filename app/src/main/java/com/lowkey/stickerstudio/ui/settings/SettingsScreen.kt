package com.lowkey.stickerstudio.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    SettingsScreen(
        state = state,
        onSaveToken = viewModel::saveToken,
        onClearToken = viewModel::clearToken,
        onSaveOwnerUserId = viewModel::saveOwnerUserId,
        onClearOwnerUserId = viewModel::clearOwnerUserId,
        modifier = modifier
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    modifier: Modifier = Modifier,
    onSaveToken: (String) -> Boolean = { false },
    onClearToken: () -> Unit = {},
    onSaveOwnerUserId: (String) -> Boolean = { false },
    onClearOwnerUserId: () -> Unit = {}
) {
    var token by remember { mutableStateOf("") }
    var ownerUserId by remember { mutableStateOf("") }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Einstellungen",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Telegram Bot API",
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = "Erstelle einen Bot bei @BotFather und füge sein Token hier ein. " +
                "Das Token wird verschlüsselt nur auf diesem Gerät gespeichert und nicht angezeigt."
        )
        OutlinedTextField(
            value = token,
            onValueChange = { token = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(BotTokenInputTestTag),
            label = { Text("Bot-Token") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Button(
            onClick = {
                if (onSaveToken(token)) {
                    token = ""
                }
            },
            enabled = token.isNotBlank(),
            modifier = Modifier.testTag(SaveBotTokenTestTag)
        ) {
            Text("Token speichern")
        }
        if (state.tokenConfigured) {
            Text(
                text = "Ein Bot-Token ist konfiguriert.",
                modifier = Modifier.testTag(TokenConfiguredTestTag)
            )
            OutlinedButton(
                onClick = onClearToken,
                modifier = Modifier.testTag(ClearBotTokenTestTag)
            ) {
                Text("Token entfernen")
            }
        }
        Text(
            text = "Gib deine numerische Telegram-Nutzer-ID als Besitzer der Stickerpakete ein. " +
                "Das ist nicht die Bot-ID."
        )
        OutlinedTextField(
            value = ownerUserId,
            onValueChange = { value ->
                ownerUserId = value.filter { it in '0'..'9' }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(OwnerUserIdInputTestTag),
            label = { Text("Telegram-Nutzer-ID") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Button(
            onClick = {
                if (onSaveOwnerUserId(ownerUserId)) {
                    ownerUserId = ""
                }
            },
            enabled = ownerUserId.isNotBlank(),
            modifier = Modifier.testTag(SaveOwnerUserIdTestTag)
        ) {
            Text("Nutzer-ID speichern")
        }
        if (state.ownerUserIdConfigured) {
            Text(
                text = "Eine Telegram-Nutzer-ID ist konfiguriert.",
                modifier = Modifier.testTag(OwnerUserIdConfiguredTestTag)
            )
            OutlinedButton(
                onClick = onClearOwnerUserId,
                modifier = Modifier.testTag(ClearOwnerUserIdTestTag)
            ) {
                Text("Nutzer-ID entfernen")
            }
        }
        state.message?.let { message ->
            Text(
                text = message,
                color = if (state.isError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.testTag(SettingsMessageTestTag)
            )
        }
    }
}

internal const val BotTokenInputTestTag = "botTokenInput"
internal const val SaveBotTokenTestTag = "saveBotToken"
internal const val ClearBotTokenTestTag = "clearBotToken"
internal const val TokenConfiguredTestTag = "tokenConfigured"
internal const val OwnerUserIdInputTestTag = "ownerUserIdInput"
internal const val SaveOwnerUserIdTestTag = "saveOwnerUserId"
internal const val ClearOwnerUserIdTestTag = "clearOwnerUserId"
internal const val OwnerUserIdConfiguredTestTag = "ownerUserIdConfigured"
internal const val SettingsMessageTestTag = "settingsMessage"
