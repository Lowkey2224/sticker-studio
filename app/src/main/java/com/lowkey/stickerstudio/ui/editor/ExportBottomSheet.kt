package com.lowkey.stickerstudio.ui.editor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.lowkey.stickerstudio.data.StickerSpecs

@Composable
fun ExportTool(
    viewModel: EditorViewModel,
    modifier: Modifier = Modifier,
    onSaved: (Uri) -> Unit = {}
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
            }
        )
    }
}

@Composable
fun ExportBottomSheet(
    viewModel: EditorViewModel,
    onDismissRequest: () -> Unit,
    onSaved: (Uri) -> Unit = {},
    onSaveError: (Throwable) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    ExportBottomSheet(
        state = state,
        onDismissRequest = onDismissRequest,
        onSaved = onSaved,
        onSaveError = onSaveError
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
    maxBytes: Int = StickerSpecs.STATIC_MAX_BYTES
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val bitmap = remember(state, density.density, density.fontScale) {
        renderStickerComposite(state, density.density, density.fontScale)
    }
    val export = remember(bitmap, maxBytes) { encodeAdaptiveWebp(bitmap, maxBytes) }
    val currentExport = rememberUpdatedState(export)
    val currentOnSaved = rememberUpdatedState(onSaved)
    val currentOnSaveError = rememberUpdatedState(onSaveError)
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val createDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/webp")
    ) { uri ->
        if (uri != null) {
            try {
                writeWebpToUri(context, uri, currentExport.value.data)
                errorMessage = null
                currentOnSaved.value(uri)
            } catch (error: Exception) {
                errorMessage = error.message ?: "Speichern fehlgeschlagen"
                currentOnSaveError.value(error)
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
            errorMessage?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    errorMessage = null
                    createDocument.launch("sticker.webp")
                },
                enabled = export.withinLimit,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(ExportSaveTestTag)
            ) {
                Text("Speichern")
            }
        }
    }
}

internal const val ExportToolTestTag = "exportTool"
internal const val ExportSheetTestTag = "exportSheet"
internal const val ExportSizeTestTag = "exportSize"
internal const val ExportWarningTestTag = "exportWarning"
internal const val ExportSaveTestTag = "exportSave"
