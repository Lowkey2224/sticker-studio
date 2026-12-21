@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.lowkey.stickerstudio.ui.packs

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.data.Sticker
import com.lowkey.stickerstudio.data.StickerRepository
import com.lowkey.stickerstudio.data.StickerSpecs
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class PacksViewModel(
    private val repository: StickerRepository,
    private val context: Context? = null
) : ViewModel() {

    val packs: Flow<List<PackListItem>> = repository.getPacks().flatMapLatest { packList ->
        if (packList.isEmpty()) {
            flowOf(emptyList<PackListItem>())
        } else {
            combine(
                packList.map { pack ->
                    repository.getStickersByPack(pack.id).map { stickers ->
                        packListItem(pack, stickers, context)
                    }
                }
            ) { items ->
                items.toList()
            }
        }
    }

    fun getPack(packId: String): Flow<Pack?> = repository.getPackById(packId)

    fun getStickers(packId: String): Flow<List<Sticker>> =
        repository.getStickersByPack(packId)

    suspend fun addStickerToPack(
        packId: String,
        filePath: String,
        emoji: String,
        stickerId: String = UUID.randomUUID().toString()
    ): Sticker {
        require(repository.getPackById(packId).first() != null) { "Pack nicht gefunden" }
        require(filePath.isNotBlank()) { "Dateipfad darf nicht leer sein" }
        val trimmedEmoji = emoji.trim()
        require(trimmedEmoji.isNotEmpty()) { "Emoji darf nicht leer sein" }
        val order = repository.getStickersByPack(packId).first().size
        val sticker = Sticker(
            id = stickerId,
            packId = packId,
            filePath = filePath,
            emoji = trimmedEmoji,
            order = order
        )
        repository.insertSticker(sticker)
        return sticker
    }

    suspend fun setStickerEmoji(sticker: Sticker, emoji: String) {
        val trimmedEmoji = emoji.trim()
        require(trimmedEmoji.isNotEmpty()) { "Emoji darf nicht leer sein" }
        repository.updateSticker(sticker.copy(emoji = trimmedEmoji))
    }

    suspend fun deleteSticker(sticker: Sticker) {
        repository.deleteSticker(sticker)
    }

    suspend fun moveSticker(sticker: Sticker, direction: Int) {
        require(direction == -1 || direction == 1) { "Direction must be -1 or 1" }
        val stickers = repository.getStickersByPack(sticker.packId).first()
        val index = stickers.indexOfFirst { it.id == sticker.id }
        if (index < 0) return
        val target = index + direction
        if (target !in stickers.indices) return

        val reordered = stickers.toMutableList()
        val moved = reordered.removeAt(index)
        reordered.add(target, moved)
        reordered.forEachIndexed { order, item ->
            if (item.order != order) {
                repository.updateSticker(item.copy(order = order))
            }
        }
    }

    suspend fun createPack(name: String, emoji: String) {
        val trimmedName = name.trim()
        val trimmedEmoji = emoji.trim()
        require(trimmedName.isNotEmpty()) { "Name darf nicht leer sein" }
        require(trimmedEmoji.isNotEmpty()) { "Emoji darf nicht leer sein" }

        repository.insertPack(
            Pack(
                id = UUID.randomUUID().toString(),
                name = trimmedName,
                emoji = trimmedEmoji,
                coverPath = null,
                createdAt = System.currentTimeMillis()
            )
        )
    }
}

class PacksViewModelFactory(
    private val repository: StickerRepository,
    private val context: Context? = null
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(PacksViewModel::class.java))
        @Suppress("UNCHECKED_CAST")
        return PacksViewModel(repository, context) as T
    }
}

data class PackListItem(
    val pack: Pack,
    val stickerCount: Int,
    val validStickerCount: Int
) {
    val progress: Float
        get() = if (stickerCount == 0) {
            0f
        } else {
            validStickerCount.toFloat() / stickerCount.toFloat()
        }

    val isReady: Boolean
        get() = stickerCount > 0 && validStickerCount == stickerCount
}

internal fun packListItem(
    pack: Pack,
    stickers: List<Sticker>,
    context: Context? = null
): PackListItem = PackListItem(
    pack = pack,
    stickerCount = stickers.size,
    validStickerCount = stickers.count { isValidExportedSticker(it, context) }
)

internal fun isValidExportedSticker(sticker: Sticker, context: Context? = null): Boolean {
    if (sticker.filePath.startsWith("content://")) {
        if (context == null) return false
        val size = try {
            context.contentResolver.query(
                Uri.parse(sticker.filePath),
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use -1L
                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (index < 0 || cursor.isNull(index)) -1L else cursor.getLong(index)
            } ?: -1L
        } catch (_: Exception) {
            -1L
        }
        return size > 0L && size <= StickerSpecs.STATIC_MAX_BYTES.toLong()
    }

    val path = sticker.filePath.removePrefix("file://")
    val file = File(path)
    val length = file.length()
    return file.isFile &&
        length > 0L &&
        length <= StickerSpecs.STATIC_MAX_BYTES.toLong()
}
