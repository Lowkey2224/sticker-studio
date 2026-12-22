package com.lowkey.stickerstudio.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

internal val CommonEmojis = listOf(
    "😀", "😃", "😄", "😁", "😂", "🤣", "😊", "😍",
    "😘", "😎", "🤔", "😢", "😭", "😡", "👍", "👎",
    "👏", "🙏", "💪", "🎉", "🔥", "❤️", "💔", "✅",
    "⭐", "🌈", "☀️", "🌙", "🍕", "🍔", "🐱", "🐶"
)

private val TextColorOptions = listOf(
    TextColorOption("Weiß", Color.White),
    TextColorOption("Schwarz", Color.Black),
    TextColorOption("Rot", Color(0xFFE06666)),
    TextColorOption("Blau", Color(0xFF64B5EF)),
    TextColorOption("Grün", Color(0xFF81C784)),
    TextColorOption("Gelb", Color(0xFFFFD54F))
)

@Composable
fun EditorTools(
    viewModel: EditorViewModel,
    modifier: Modifier = Modifier,
    showLayerChips: Boolean = true
) {
    val state by viewModel.state.collectAsState()
    EditorTools(
        layers = state.layers,
        selectedId = state.selectedId,
        onSelectLayer = { viewModel.selectLayer(it) },
        onAddText = { viewModel.addTextLayer(it) },
        onAddEmoji = { viewModel.addEmojiLayer(it) },
        modifier = modifier,
        showLayerChips = showLayerChips
    )
}

@Composable
fun EditorTools(
    layers: List<StickerLayer>,
    selectedId: String?,
    onSelectLayer: (String) -> Unit,
    onAddText: (TextSpec) -> Unit,
    onAddEmoji: (String) -> Unit,
    modifier: Modifier = Modifier,
    showLayerChips: Boolean = true
) {
    var showTextDialog by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showLayerChips) {
            EditorLayerChips(
                layers = layers,
                selectedId = selectedId,
                onSelectLayer = onSelectLayer,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { showTextDialog = true },
                modifier = Modifier.testTag(TextToolTestTag)
            ) {
                Text("🅰️ Text")
            }
            Button(
                onClick = { showEmojiPicker = true },
                modifier = Modifier.testTag(EmojiToolTestTag)
            ) {
                Text("😀 Emoji")
            }
        }
    }

    if (showTextDialog) {
        TextLayerDialog(
            onDismissRequest = { showTextDialog = false },
            onConfirm = {
                onAddText(it)
                showTextDialog = false
            }
        )
    }
    if (showEmojiPicker) {
        EmojiPickerDialog(
            onDismissRequest = { showEmojiPicker = false },
            onEmojiSelected = {
                onAddEmoji(it)
                showEmojiPicker = false
            }
        )
    }
}

@Composable
fun EditorLayerChips(
    layers: List<StickerLayer>,
    selectedId: String?,
    onSelectLayer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.testTag(LayerChipsTestTag),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items = layers, key = { it.id }) { layer ->
            FilterChip(
                selected = layer.id == selectedId,
                onClick = { onSelectLayer(layer.id) },
                label = { Text(layerChipLabel(layer), maxLines = 1) },
                modifier = Modifier.testTag(layerChipTestTag(layer.id))
            )
        }
    }
}

@Composable
fun TextLayerDialog(
    onDismissRequest: () -> Unit,
    onConfirm: (TextSpec) -> Unit,
    initialText: String = "",
    initialColor: Color = Color.White,
    initialFontSizeSp: Float = 24f
) {
    var text by remember { mutableStateOf(initialText) }
    var color by remember { mutableStateOf(initialColor) }
    var fontSize by remember { mutableStateOf(initialFontSizeSp.coerceIn(12f, 72f)) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Text hinzufügen") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(TextContentInputTestTag),
                    label = { Text("Inhalt") },
                    singleLine = true
                )
                Text("Farbe", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TextColorOptions) { option ->
                        FilterChip(
                            selected = color == option.color,
                            onClick = { color = option.color },
                            label = { Text(option.name) }
                        )
                    }
                }
                Text("Textgröße: ${fontSize.roundToInt()} sp")
                Slider(
                    value = fontSize,
                    onValueChange = { fontSize = it },
                    valueRange = 12f..72f,
                    steps = 59,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(TextSizeSliderTestTag)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        TextSpec(
                            text = text.trim(),
                            fontSizeSp = fontSize,
                            color = color
                        )
                    )
                },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag(ConfirmTextLayerTestTag)
            ) {
                Text("Hinzufügen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Abbrechen")
            }
        }
    )
}

@Composable
fun EmojiPickerDialog(
    onDismissRequest: () -> Unit,
    onEmojiSelected: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Emoji auswählen") },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .testTag(EmojiPickerGridTestTag),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(CommonEmojis) { emoji ->
                    TextButton(
                        onClick = { onEmojiSelected(emoji) },
                        modifier = Modifier.testTag(emojiOptionTestTag(emoji))
                    ) {
                        Text(emoji, fontSize = 28.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Abbrechen")
            }
        }
    )
}

internal fun layerChipLabel(layer: StickerLayer): String = when (val image = layer.image) {
    is ImageSpec -> "🖼️ Bild"
    is TextSpec -> "🅰️ ${image.text}"
    is EmojiSpec -> image.emoji
}

internal fun layerChipTestTag(id: String): String = "layerChip-$id"
internal fun emojiOptionTestTag(emoji: String): String = "emojiOption-$emoji"

internal const val TextToolTestTag = "textTool"
internal const val EmojiToolTestTag = "emojiTool"
internal const val LayerChipsTestTag = "layerChips"
internal const val TextContentInputTestTag = "textContentInput"
internal const val TextSizeSliderTestTag = "textSizeSlider"
internal const val ConfirmTextLayerTestTag = "confirmTextLayer"
internal const val EmojiPickerGridTestTag = "emojiPickerGrid"

private data class TextColorOption(
    val name: String,
    val color: Color
)
