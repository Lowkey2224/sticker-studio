@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.lowkey.stickerstudio.ui.packs

import androidx.lifecycle.ViewModel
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
import kotlinx.coroutines.flow.map

class PacksViewModel(
    private val repository: StickerRepository
) : ViewModel() {

    val packs: Flow<List<PackListItem>> = repository.getPacks().flatMapLatest { packList ->
        if (packList.isEmpty()) {
            flowOf(emptyList<PackListItem>())
        } else {
            combine(
                packList.map { pack ->
                    repository.getStickersByPack(pack.id).map { stickers ->
                        packListItem(pack, stickers)
                    }
                }
            ) { items ->
                items.toList()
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

internal fun packListItem(pack: Pack, stickers: List<Sticker>): PackListItem =
    PackListItem(
        pack = pack,
        stickerCount = stickers.size,
        validStickerCount = stickers.count(::isValidExportedSticker)
    )

internal fun isValidExportedSticker(sticker: Sticker): Boolean {
    val file = File(sticker.filePath)
    val length = file.length()
    return file.isFile &&
        length > 0L &&
        length <= StickerSpecs.STATIC_MAX_BYTES.toLong()
}
