package com.lowkey.stickerstudio.ui.packs

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.data.Sticker
import com.lowkey.stickerstudio.ui.editor.EmojiPickerDialog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@Composable
fun PackDetailScreen(
    viewModel: PacksViewModel,
    packId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onExportComplete: (PackExportResult) -> Unit = {},
    telegramUploadViewModel: TelegramUploadViewModel? = null
) {
    val pack by viewModel.getPack(packId).collectAsState(initial = null)
    val stickers by viewModel.getStickers(packId).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val fallbackUploadState = remember { MutableStateFlow(TelegramUploadUiState()) }
    val telegramState by (telegramUploadViewModel?.state ?: fallbackUploadState)
        .collectAsState()

    PackDetailScreen(
        pack = pack,
        stickers = stickers,
        onBack = onBack,
        modifier = modifier,
        onEmojiChange = { sticker, emoji ->
            scope.launch { viewModel.setStickerEmoji(sticker, emoji) }
        },
        onDelete = { sticker ->
            scope.launch { viewModel.deleteSticker(sticker) }
        },
        onMove = { sticker, direction ->
            scope.launch { viewModel.moveSticker(sticker, direction) }
        },
        onExportComplete = onExportComplete,
        telegramState = telegramState,
        onTelegramPublish = {
            pack?.let { currentPack ->
                telegramUploadViewModel?.publish(currentPack, stickers)
            }
        }
    )
}

@Composable
fun PackDetailScreen(
    pack: Pack?,
    stickers: List<Sticker>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onEmojiChange: (Sticker, String) -> Unit = { _, _ -> },
    onDelete: (Sticker) -> Unit = {},
    onMove: (Sticker, Int) -> Unit = { _, _ -> },
    onExportComplete: (PackExportResult) -> Unit = {},
    telegramState: TelegramUploadUiState = TelegramUploadUiState(),
    onTelegramPublish: () -> Unit = {}
) {
    var previewSticker by remember { mutableStateOf<Sticker?>(null) }
    var actionSticker by remember { mutableStateOf<Sticker?>(null) }
    var emojiSticker by remember { mutableStateOf<Sticker?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag(PackBackTestTag)
            ) {
                Text("←", fontSize = 24.sp)
            }
            Text(
                text = pack?.name ?: "Paket",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (stickers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("Noch keine Sticker")
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag(PackGridTestTag),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = stickers, key = { it.id }) { sticker ->
                    StickerTile(
                        sticker = sticker,
                        onPreview = { previewSticker = sticker },
                        onActions = { actionSticker = sticker },
                        onEmoji = { emojiSticker = sticker }
                    )
                }
            }
        }
        pack?.let {
            PackExportButtons(
                pack = it,
                stickers = stickers,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                onExportComplete = onExportComplete
            )
            TelegramPublishButton(
                stickers = stickers,
                state = telegramState,
                onPublish = onTelegramPublish,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
            )
        }
    }

    previewSticker?.let { sticker ->
        Dialog(
            onDismissRequest = { previewSticker = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { previewSticker = null }
            ) {
                AsyncImage(
                    model = sticker.filePath,
                    contentDescription = "Vollbild ${sticker.id}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                TextButton(
                    onClick = { previewSticker = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag(PreviewCloseTestTag)
                ) {
                    Text("✕", color = Color.White, fontSize = 24.sp)
                }
            }
        }
    }

    actionSticker?.let { sticker ->
        val index = stickers.indexOfFirst { it.id == sticker.id }
        AlertDialog(
            onDismissRequest = { actionSticker = null },
            title = { Text(sticker.id) },
            text = {
                Column {
                    TextButton(
                        onClick = {
                            actionSticker = null
                            emojiSticker = sticker
                        },
                        modifier = Modifier.testTag(StickerEmojiActionTestTag)
                    ) {
                        Text("Emoji ändern")
                    }
                    TextButton(
                        onClick = {
                            onMove(sticker, -1)
                            actionSticker = null
                        },
                        enabled = index > 0,
                        modifier = Modifier.testTag(StickerMoveLeftTestTag)
                    ) {
                        Text("⬅️ Verschieben")
                    }
                    TextButton(
                        onClick = {
                            onMove(sticker, 1)
                            actionSticker = null
                        },
                        enabled = index in 0 until stickers.lastIndex,
                        modifier = Modifier.testTag(StickerMoveRightTestTag)
                    ) {
                        Text("➡️ Verschieben")
                    }
                    TextButton(
                        onClick = {
                            onDelete(sticker)
                            actionSticker = null
                        },
                        modifier = Modifier.testTag(StickerDeleteTestTag)
                    ) {
                        Text("Löschen")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionSticker = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    emojiSticker?.let { sticker ->
        EmojiPickerDialog(
            onDismissRequest = { emojiSticker = null },
            onEmojiSelected = {
                onEmojiChange(sticker, it)
                emojiSticker = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StickerTile(
    sticker: Sticker,
    onPreview: () -> Unit,
    onActions: () -> Unit,
    onEmoji: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .combinedClickable(
                    onClick = onPreview,
                    onLongClick = onActions
                )
                .testTag(stickerTileTestTag(sticker.id))
        ) {
            AsyncImage(
                model = sticker.filePath,
                contentDescription = "Sticker ${sticker.id}",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            )
            TextButton(
                onClick = onEmoji,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .testTag(stickerEmojiTestTag(sticker.id))
                    .semantics { contentDescription = "Emoji für ${sticker.id}" }
            ) {
                Text(sticker.emoji.ifBlank { "➕" }, fontSize = 20.sp)
            }
        }
    }
}

internal fun stickerTileTestTag(id: String): String = "stickerTile-$id"
internal fun stickerEmojiTestTag(id: String): String = "stickerEmoji-$id"

internal const val PackGridTestTag = "packGrid"
internal const val PackBackTestTag = "packBack"
internal const val PreviewCloseTestTag = "previewClose"
internal const val StickerEmojiActionTestTag = "stickerEmojiAction"
internal const val StickerMoveLeftTestTag = "stickerMoveLeft"
internal const val StickerMoveRightTestTag = "stickerMoveRight"
internal const val StickerDeleteTestTag = "stickerDelete"
