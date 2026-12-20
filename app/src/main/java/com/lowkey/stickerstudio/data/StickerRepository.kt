package com.lowkey.stickerstudio.data

import kotlinx.coroutines.flow.Flow

class StickerRepository(
    private val packDao: PackDao,
    private val stickerDao: StickerDao
) {
    fun getPacks(): Flow<List<Pack>> = packDao.getAllPacks()

    fun getPackById(id: String): Flow<Pack?> = packDao.getPackById(id)

    fun getStickerById(id: String): Flow<Sticker?> = stickerDao.getStickerById(id)

    fun getStickersByPack(packId: String): Flow<List<Sticker>> =
        stickerDao.getStickersByPack(packId)

    fun recentStickers(limit: Int): Flow<List<Sticker>> = stickerDao.recentStickers(limit)

    suspend fun insertPack(pack: Pack) = packDao.insert(pack)

    suspend fun updatePack(pack: Pack) = packDao.update(pack)

    suspend fun deletePack(pack: Pack) = packDao.delete(pack)

    suspend fun insertSticker(sticker: Sticker) = stickerDao.insert(sticker)

    suspend fun updateSticker(sticker: Sticker) = stickerDao.update(sticker)

    suspend fun deleteSticker(sticker: Sticker) = stickerDao.delete(sticker)
}
