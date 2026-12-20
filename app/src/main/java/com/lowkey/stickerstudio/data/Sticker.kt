package com.lowkey.stickerstudio.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "stickers",
    foreignKeys = [
        ForeignKey(
            entity = Pack::class,
            parentColumns = ["id"],
            childColumns = ["packId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["packId"])]
)
data class Sticker(
    @PrimaryKey val id: String,
    val packId: String,
    val filePath: String,
    val emoji: String,
    @ColumnInfo(name = "sort_order") val order: Int
)
