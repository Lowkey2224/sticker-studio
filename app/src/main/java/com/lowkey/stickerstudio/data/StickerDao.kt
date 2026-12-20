package com.lowkey.stickerstudio.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StickerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sticker: Sticker)

    @Update
    suspend fun update(sticker: Sticker)

    @Delete
    suspend fun delete(sticker: Sticker)

    @Query("SELECT * FROM stickers WHERE id = :id")
    fun getStickerById(id: String): Flow<Sticker?>

    @Query("SELECT * FROM stickers WHERE packId = :packId ORDER BY sort_order ASC")
    fun getStickersByPack(packId: String): Flow<List<Sticker>>

    @Query("SELECT * FROM stickers ORDER BY rowid DESC LIMIT :limit")
    fun recentStickers(limit: Int): Flow<List<Sticker>>
}
