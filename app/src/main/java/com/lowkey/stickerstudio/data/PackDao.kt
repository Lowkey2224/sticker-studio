package com.lowkey.stickerstudio.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PackDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pack: Pack)

    @Update
    suspend fun update(pack: Pack)

    @Delete
    suspend fun delete(pack: Pack)

    @Query("SELECT * FROM packs ORDER BY createdAt DESC")
    fun getAllPacks(): Flow<List<Pack>>

    @Query("SELECT * FROM packs WHERE id = :id")
    fun getPackById(id: String): Flow<Pack?>
}
