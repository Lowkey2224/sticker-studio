package com.lowkey.stickerstudio.ui.editor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.lowkey.stickerstudio.data.StickerSpecs
import com.lowkey.stickerstudio.ui.packs.PackListItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ExportTool(
    viewModel: EditorViewModel,
    modifier: Modifier = Modifier,
    onSaved: (Uri) -> Unit = {},
    packs: List<PackListItem> = emptyList(),
    onAddToPack: suspend (String, String, Uri) -> Unit = { _, _, _ -> }
) {
    val state by viewModel.state.collectAsState()
    var showExport by remember { mutableStateOf(false) }

    Button(
        onClick = { showExport = true },
        enabled = state.baseBitmap != null || state.layers.isNotEmpty(),
        modifier = modifier.testTag(ExportToolTestTag)
    ) {
        Text("Export")
    }
    if (showExport) {
        ExportBottomSheet(
            state = state,
            onDismissRequest = { showExport = false },
            onSaved = {
                showExport = false
                onSaved(it)
            },
            packs = packs,
            onAddToPack = onAddToPack
        )
    }
}

@Composable
fun ExportBottomSheet(
    viewModel: EditorViewModel,
    onDismissRequest: () -> Unit,
    onSaved: (Uri) -> Unit = {},
    onSaveError: (Throwable) -> Unit = {},
    packs: List<PackListItem> = emptyList(),
    onAddToPack: suspend (String, String, Uri) -> Unit = { _, _, _ -> }
) {
    val state by viewModel.state.collectAsState()
    ExportBottomSheet(
        state = state,
        onDismissRequest = onDismissRequest,
        onSaved = onSaved,
        onSaveError = onSaveError,
        packs = packs,
        onAddToPack = onAddToPack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportBottomSheet(
    state: EditorState,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    onSaved: (Uri) -> Unit = {},
    onSaveError: (Throwable) -> Unit = {},
    maxBytes: Int = StickerSpecs.STATIC_MAX_BYTES,
    packs: List<PackListItem> = emptyList(),
    onAddToPack: suspend (String, String, Uri) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val bitmap = remember(state, density.density, density.fontScale) {
        renderStickerComposite(state, density.density, density.fontScale)
    }
    val export = remember(bitmap, maxBytes) { encodeAdaptiveWebp(bitmap, maxBytes) }
    val currentExport = rememberUpdatedState(export)
    val currentOnSaved = rememberUpdatedState(onSaved)
    val currentOnSaveError = rememberUpdatedState(onSaveError)
    val currentOnAddToPack = rememberUpdatedState(onAddToPack)
    var selectedPackId by remember(packs) {
        mutableStateOf(packs.firstOrNull()?.pack?.id)
    }
    var packEmoji by remember { mutableStateOf("😀") }
    val currentSelectedPackId = rememberUpdatedState(selectedPackId)
    val currentPackEmoji = rememberUpdatedState(packEmoji)
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    val createDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/webp")
    ) { uri ->
        if (uri != null && !isSaving) {
            isSaving = true
            errorMessage = null
            scope.launch {
                try {
                    saveWebpExport(
                        context = context,
                        uri = uri,
                        data = currentExport.value.data,
                        packId = currentSelectedPackId.value,
                        emoji = currentPackEmoji.value,
                        onAddToPack = currentOnAddToPack.value
                    )
                    currentOnSaved.value(uri)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    errorMessage = error.message ?: "Speichern fehlgeschlagen"
                    currentOnSaveError.value(error)
                } finally {
                    isSaving = false
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .testTag(ExportSheetTestTag),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Sticker exportieren", style = MaterialTheme.typography.titleLarge)
            Text("Format WEBP · ${export.width}×${export.height} px")
            Text(
                text = "Dateigröße: ${formatFileSize(export.data.size)} · Qualität ${export.quality} %",
                modifier = Modifier.testTag(ExportSizeTestTag)
            )
            if (!export.withinLimit) {
                Text(
                    text = "Warnung: Dateigröße über 512 KB",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(ExportWarningTestTag)
                )
            }
            if (packs.isNotEmpty()) {
                Text("In Paket aufnehmen")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items = packs, key = { it.pack.id }) { item ->
                        FilterChip(
                            selected = selectedPackId == item.pack.id,
                            onClick = { selectedPackId = item.pack.id },
                            label = { Text(item.pack.name) },
                            modifier = Modifier.testTag(exportPackTestTag(item.pack.id))
                        )
                    }
                }
                OutlinedTextField(
                    value = packEmoji,
                    onValueChange = { packEmoji = it },
                    label = { Text("Emoji für Sticker") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(ExportPackEmojiTestTag)
                )
            }
            errorMessage?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    errorMessage = null
                    createDocument.launch("sticker.webp")
                },
                enabled = !isSaving && export.withinLimit &&
                    (packs.isEmpty() || (selectedPackId != null && packEmoji.isNotBlank())),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(ExportSaveTestTag)
            ) {
                Text(if (isSaving) "Speichern…" else "Speichern")
            }
        }
    }
}

internal fun exportPackTestTag(id: String): String = "exportPack-$id"

internal const val ExportPackEmojiTestTag = "exportPackEmoji"
internal const val ExportToolTestTag = "exportTool"
internal const val ExportSheetTestTag = "exportSheet"
internal const val ExportSizeTestTag = "exportSize"
internal const val ExportWarningTestTag = "exportWarning"
internal const val ExportSaveTestTag = "exportSave"
