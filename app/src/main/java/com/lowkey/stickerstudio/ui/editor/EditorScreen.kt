package com.lowkey.stickerstudio.ui.editor

import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.lowkey.stickerstudio.ui.packs.PackListItem

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    modifier: Modifier = Modifier,
    packs: List<PackListItem> = emptyList(),
    onAddToPack: suspend (String, String, Uri) -> Unit = { _, _, _ -> },
    onBack: () -> Unit = {},
    onSaved: (Uri) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag(EditorBackTestTag)
            ) {
                Text("←")
            }
            Text(
                text = "Editor",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { viewModel.undo() },
                enabled = viewModel.canUndo(),
                modifier = Modifier.testTag(EditorUndoTestTag)
            ) {
                Text("↶")
            }
            IconButton(
                onClick = { viewModel.redo() },
                enabled = viewModel.canRedo(),
                modifier = Modifier.testTag(EditorRedoTestTag)
            ) {
                Text("↷")
            }
            ExportTool(
                viewModel = viewModel,
                packs = packs,
                onAddToPack = onAddToPack,
                onSaved = {
                    statusMessage = "WEBP exportiert."
                    onSaved(it)
                }
            )
        }

        EditorCanvas(
            state = state,
            onSelectLayer = viewModel::selectLayer,
            onDeleteLayer = viewModel::removeLayer,
            onMoveLayer = viewModel::moveLayer,
            onTransformLayer = viewModel::transformLayer,
            onPanView = viewModel::panView,
            onZoomView = viewModel::zoomView,
            onResetView = viewModel::resetView,
            onModeChange = viewModel::setMode,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EditorLayerChips(
                layers = state.layers,
                selectedId = state.selectedId,
                onSelectLayer = viewModel::selectLayer,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BaseBitmapTools(viewModel)
                EditorTools(
                    viewModel = viewModel,
                    showLayerChips = false
                )
                DrawTool(viewModel)
            }
            statusMessage?.let {
                Text(
                    text = it,
                    modifier = Modifier.testTag(EditorStatusTestTag)
                )
            }
        }
    }
}

internal const val EditorBackTestTag = "editorBack"
internal const val EditorUndoTestTag = "editorUndo"
internal const val EditorRedoTestTag = "editorRedo"
internal const val EditorStatusTestTag = "editorStatus"
