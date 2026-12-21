package com.lowkey.stickerstudio.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class StickerRepositoryTest {

    private class FakePackDao : PackDao {
        val packs = mutableListOf<Pack>()

        override suspend fun insert(pack: Pack) {
            packs.removeAll { it.id == pack.id }
            packs.add(pack)
        }

        override suspend fun update(pack: Pack) {
            packs.removeAll { it.id == pack.id }
            packs.add(pack)
        }

        override suspend fun delete(pack: Pack) {
            packs.removeAll { it.id == pack.id }
        }

        override fun getAllPacks(): Flow<List<Pack>> = flowOf(packs.toList())

        override fun getPackById(id: String): Flow<Pack?> =
            flowOf(packs.find { it.id == id })
    }

    private class FakeStickerDao : StickerDao {
        val stickers = mutableListOf<Sticker>()

        override suspend fun insert(sticker: Sticker) {
            stickers.removeAll { it.id == sticker.id }
            stickers.add(sticker)
        }

        override suspend fun update(sticker: Sticker) {
            stickers.removeAll { it.id == sticker.id }
            stickers.add(sticker)
        }

        override suspend fun delete(sticker: Sticker) {
            stickers.removeAll { it.id == sticker.id }
        }

        override fun getStickerById(id: String): Flow<Sticker?> =
            flowOf(stickers.find { it.id == id })

        override fun getStickersByPack(packId: String): Flow<List<Sticker>> =
            flowOf(stickers.filter { it.packId == packId }.sortedBy { it.order })

        override fun recentStickers(limit: Int): Flow<List<Sticker>> =
            flowOf(stickers.takeLast(limit).reversed())
    }

    private lateinit var packDao: FakePackDao
    private lateinit var stickerDao: FakeStickerDao
    private lateinit var repository: StickerRepository

    @Before
    fun setUp() {
        packDao = FakePackDao()
        stickerDao = FakeStickerDao()
        repository = StickerRepository(packDao, stickerDao)
    }

    private fun pack(id: String, name: String = "Pack $id") =
        Pack(id = id, name = name, emoji = "🎨", coverPath = null, createdAt = 1000L)

    private fun sticker(id: String, packId: String = "p1", order: Int = 0) =
        Sticker(id = id, packId = packId, filePath = "/tmp/$id.webp", emoji = "😀", order = order)

    @Test
    fun insertPack_thenGetPacks_returnsInserted() = runTest {
        repository.insertPack(pack("p1"))

        val packs = repository.getPacks().first()
        assertEquals(1, packs.size)
        assertEquals("p1", packs[0].id)
    }

    @Test
    fun getPackById_existingId_returnsPack() = runTest {
        repository.insertPack(pack("p1"))
        repository.insertPack(pack("p2"))

        val result = repository.getPackById("p2").first()
        assertEquals("p2", result?.id)
    }

    @Test
    fun getPackById_missingId_returnsNull() = runTest {
        assertNull(repository.getPackById("nope").first())
    }

    @Test
    fun updatePack_replacesExisting() = runTest {
        repository.insertPack(pack("p1", "Old Name"))
        repository.updatePack(pack("p1", "New Name"))

        val result = repository.getPackById("p1").first()
        assertEquals("New Name", result?.name)
        assertEquals(1, repository.getPacks().first().size)
    }

    @Test
    fun deletePack_removesPack() = runTest {
        repository.insertPack(pack("p1"))
        repository.deletePack(pack("p1"))

        assertEquals(0, repository.getPacks().first().size)
    }

    @Test
    fun insertSticker_thenGetStickerById_returnsSticker() = runTest {
        repository.insertSticker(sticker("s1"))

        val result = repository.getStickerById("s1").first()
        assertEquals("s1", result?.id)
        assertEquals("p1", result?.packId)
    }

    @Test
    fun getStickerById_missingId_returnsNull() = runTest {
        assertNull(repository.getStickerById("nope").first())
    }

    @Test
    fun getStickersByPack_returnsOnlyMatchingPack_sortedByOrder() = runTest {
        repository.insertSticker(sticker("s1", "p1", order = 2))
        repository.insertSticker(sticker("s2", "p1", order = 0))
        repository.insertSticker(sticker("s3", "p2", order = 1))
        repository.insertSticker(sticker("s4", "p1", order = 1))

        val result = repository.getStickersByPack("p1").first()
        assertEquals(listOf("s2", "s4", "s1"), result.map { it.id })
    }

    @Test
    fun getStickersByPack_emptyPack_returnsEmptyList() = runTest {
        repository.insertSticker(sticker("s1", "p1"))

        assertEquals(0, repository.getStickersByPack("p99").first().size)
    }

    @Test
    fun recentStickers_respectsLimit() = runTest {
        repository.insertSticker(sticker("s1"))
        repository.insertSticker(sticker("s2"))
        repository.insertSticker(sticker("s3"))

        val result = repository.recentStickers(2).first()
        assertEquals(2, result.size)
        assertEquals(listOf("s3", "s2"), result.map { it.id })
    }

    @Test
    fun updateSticker_replacesExisting() = runTest {
        repository.insertSticker(sticker("s1"))
        repository.updateSticker(sticker("s1").copy(emoji = "🎉"))

        val result = repository.getStickerById("s1").first()
        assertEquals("🎉", result?.emoji)
        assertEquals(1, stickerDao.stickers.size)
    }

    @Test
    fun deleteSticker_removesSticker() = runTest {
        repository.insertSticker(sticker("s1"))
        repository.deleteSticker(sticker("s1"))

        assertNull(repository.getStickerById("s1").first())
    }
}
