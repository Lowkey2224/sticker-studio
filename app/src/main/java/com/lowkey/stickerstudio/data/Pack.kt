package com.lowkey.stickerstudio.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "packs")
data class Pack(
    @PrimaryKey val id: String,
    val name: String,
    val emoji: String,
    val coverPath: String?,
    val createdAt: Long
)
