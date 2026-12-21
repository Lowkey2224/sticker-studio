package com.lowkey.stickerstudio.ui.packs

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.data.Sticker
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PackExportButtons(
    pack: Pack,
    stickers: List<Sticker>,
    modifier: Modifier = Modifier,
    onExportComplete: (PackExportResult) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val openDocumentTree = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            scope.launch {
                try {
                    val uris = withContext(Dispatchers.IO) {
                        context.contentResolver.takePersistableUriPermission(
                            treeUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        )
                        exportPackToFolder(context, pack, stickers, treeUri)
                    }
                    statusMessage = "${uris.size} Sticker exportiert"
                    onExportComplete(PackExportResult(pack.id, uris))
                } catch (error: Exception) {
                    statusMessage = error.message ?: "Export fehlgeschlagen"
                }
            }
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { openDocumentTree.launch(null) },
                enabled = stickers.isNotEmpty(),
                modifier = Modifier.testTag(ExportFolderTestTag)
            ) {
                Text("⬇️ Alle exportieren")
            }
            Button(
                onClick = {
                    scope.launch {
                        try {
                            val share = withContext(Dispatchers.IO) {
                                val directory = File(context.cacheDir, "exports")
                                val zipFile = createPackZip(
                                    context,
                                    pack,
                                    stickers,
                                    directory
                                )
                                val intent = buildShareIntent(context, zipFile)
                                val uri = exportShareUri(context, zipFile)
                                intent to uri
                            }
                            val chooser = Intent.createChooser(
                                share.first,
                                "an @Stickers senden"
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(chooser)
                            statusMessage = "ZIP bereit – an @Stickers senden"
                            onExportComplete(PackExportResult(pack.id, listOf(share.second)))
                        } catch (error: Exception) {
                            statusMessage = error.message ?: "ZIP-Export fehlgeschlagen"
                        }
                    }
                },
                enabled = stickers.isNotEmpty(),
                modifier = Modifier.testTag(ExportZipTestTag)
            ) {
                Text("ZIP teilen")
            }
        }
        Text(
            text = "Kurzanleitung: Exportierte WEBP-Dateien oder ZIP an @Stickers senden.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.testTag(ExportInstructionsTestTag)
        )
        statusMessage?.let {
            Text(text = it, modifier = Modifier.testTag(ExportStatusTestTag))
        }
    }
}

internal const val ExportFolderTestTag = "exportFolder"
internal const val ExportZipTestTag = "exportZip"
internal const val ExportInstructionsTestTag = "exportInstructions"
internal const val ExportStatusTestTag = "exportStatus"
