package com.lowkey.stickerstudio.ui.editor

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lowkey.stickerstudio.data.StickerRepository
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

internal suspend fun loadEditorBitmap(
    context: Context,
    repository: StickerRepository,
    stickerId: String
): ImageBitmap? = withContext(Dispatchers.IO) {
    if (stickerId.isBlank()) return@withContext null
    val path = if (stickerId.startsWith("content://") ||
        stickerId.startsWith("file://") ||
        stickerId.startsWith("/")
    ) {
        stickerId
    } else {
        repository.getStickerById(stickerId).first()?.filePath
            ?: return@withContext null
    }
    val bitmap = if (path.startsWith("/")) {
        File(path).inputStream().use { BitmapFactory.decodeStream(it) }
    } else {
        context.contentResolver.openInputStream(Uri.parse(path))?.use {
            BitmapFactory.decodeStream(it)
        }
    }
    bitmap?.asImageBitmap()
}

class EditorViewModelFactory(
    context: Context,
    private val repository: StickerRepository,
    private val stickerId: String
) : ViewModelProvider.Factory {
    private val appContext = context.applicationContext

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(EditorViewModel::class.java))
        @Suppress("UNCHECKED_CAST")
        return EditorViewModel(
            initialBitmapLoader = {
                loadEditorBitmap(appContext, repository, stickerId)
            }
        ) as T
    }
}
