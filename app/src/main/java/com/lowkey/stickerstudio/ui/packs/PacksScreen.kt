package com.lowkey.stickerstudio.ui.packs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.ui.theme.bg
import com.lowkey.stickerstudio.ui.theme.ok
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun PacksScreen(
    viewModel: PacksViewModel,
    modifier: Modifier = Modifier,
    onPackClick: (Pack) -> Unit = {}
) {
    val packs by viewModel.packs.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    PacksScreen(
        packs = packs,
        modifier = modifier,
        onCreatePack = { name, emoji ->
            scope.launch {
                viewModel.createPack(name, emoji)
            }
        },
        onPackClick = onPackClick
    )
}

@Composable
fun PacksScreen(
    packs: List<PackListItem>,
    modifier: Modifier = Modifier,
    onCreatePack: (String, String) -> Unit = { _, _ -> },
    onPackClick: (Pack) -> Unit = {}
) {
    var showDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("") }

    fun closeDialog() {
        showDialog = false
        name = ""
        emoji = ""
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Meine Pakete",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { showDialog = true }) {
                        Text(text = "➕", fontSize = 24.sp)
                    }
                }
            }

            items(items = packs, key = { item -> item.pack.id }) { item ->
                PackCard(item, onClick = { onPackClick(item.pack) })
            }
        }

        if (showDialog) {
            AlertDialog(
                onDismissRequest = { closeDialog() },
                title = { Text("Neues Stickerpaket") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("packNameInput"),
                            label = { Text("Name") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = emoji,
                            onValueChange = { emoji = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("packEmojiInput"),
                            label = { Text("Emoji") },
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onCreatePack(name.trim(), emoji.trim())
                            closeDialog()
                        },
                        enabled = name.isNotBlank() && emoji.isNotBlank()
                    ) {
                        Text("Erstellen")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { closeDialog() }) {
                        Text("Abbrechen")
                    }
                }
            )
        }
    }
}

@Composable
private fun PackCard(item: PackListItem, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.pack.coverPath != null) {
                        AsyncImage(
                            model = item.pack.coverPath,
                            contentDescription = "Cover ${item.pack.name}",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(text = item.pack.emoji, fontSize = 28.sp)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.pack.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${item.pack.emoji} · ${item.stickerCount} Sticker",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = if (item.isReady) ok else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (item.isReady) "✓ bereit" else "in Arbeit",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isReady) {
                            bg
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            LinearProgressIndicator(
                progress = { item.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription =
                            "Fortschritt: ${(item.progress * 100).roundToInt()} %"
                    },
                color = if (item.isReady) ok else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}
