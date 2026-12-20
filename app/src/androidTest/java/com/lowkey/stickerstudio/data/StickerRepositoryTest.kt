package com.lowkey.stickerstudio.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StickerRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: StickerRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = StickerRepository(database.packDao(), database.stickerDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun repository_supportsCrudAndPackQueries() = runTest {
        val pack = testPack()
        repository.insertPack(pack)

        assertEquals(listOf(pack), repository.getPacks().first())
        assertEquals(pack, repository.getPackById(pack.id).first())

        val updatedPack = pack.copy(name = "Updated")
        repository.updatePack(updatedPack)
        assertEquals(updatedPack, repository.getPackById(pack.id).first())

        val first = testSticker(id = "one", order = 2)
        val second = testSticker(id = "two", order = 1)
        repository.insertSticker(first)
        repository.insertSticker(second)

        assertEquals(first, repository.getStickerById(first.id).first())
        assertEquals(
            listOf("two", "one"),
            repository.getStickersByPack(pack.id).first().map { it.id }
        )

        val updatedSticker = first.copy(emoji = "🔥")
        repository.updateSticker(updatedSticker)
        assertEquals(updatedSticker, repository.getStickerById(first.id).first())

        repository.deleteSticker(second)
        assertEquals(listOf(updatedSticker), repository.getStickersByPack(pack.id).first())

        repository.deletePack(updatedPack)
        assertNull(repository.getPackById(pack.id).first())
        assertTrue(repository.getStickersByPack(pack.id).first().isEmpty())
    }

    @Test
    fun recentStickers_returnsNewestFirstWithLimit() = runTest {
        repository.insertPack(testPack())
        repository.insertSticker(testSticker(id = "one", order = 0))
        repository.insertSticker(testSticker(id = "two", order = 1))
        repository.insertSticker(testSticker(id = "three", order = 2))

        assertEquals(
            listOf("three", "two"),
            repository.recentStickers(2).first().map { it.id }
        )
    }

    private fun testPack() = Pack(
        id = "pack-1",
        name = "Test Pack",
        emoji = "😀",
        coverPath = null,
        createdAt = 1L
    )

    private fun testSticker(id: String, order: Int) = Sticker(
        id = id,
        packId = "pack-1",
        filePath = "/stickers/$id.webp",
        emoji = "😀",
        order = order
    )
}
