package com.lowkey.stickerstudio.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [Pack::class, Sticker::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun packDao(): PackDao
    abstract fun stickerDao(): StickerDao
}
