@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.lowkey.stickerstudio.ui.packs

import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.data.PackDao
import com.lowkey.stickerstudio.data.Sticker
import com.lowkey.stickerstudio.data.StickerDao
import com.lowkey.stickerstudio.data.StickerRepository
import com.lowkey.stickerstudio.data.StickerSpecs
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PacksViewModelTest {

    private class FakePackDao : PackDao {
        val packs = MutableStateFlow<List<Pack>>(emptyList())

        override suspend fun insert(pack: Pack) {
            packs.value = packs.value.filterNot { it.id == pack.id } + pack
        }

        override suspend fun update(pack: Pack) = insert(pack)

        override suspend fun delete(pack: Pack) {
            packs.value = packs.value.filterNot { it.id == pack.id }
        }

        override fun getAllPacks(): Flow<List<Pack>> = packs

        override fun getPackById(id: String): Flow<Pack?> =
            packs.map { current -> current.find { it.id == id } }
    }

    private class FakeStickerDao : StickerDao {
        val stickers = MutableStateFlow<List<Sticker>>(emptyList())

        override suspend fun insert(sticker: Sticker) {
            stickers.value = stickers.value.filterNot { it.id == sticker.id } + sticker
        }

        override suspend fun update(sticker: Sticker) = insert(sticker)

        override suspend fun delete(sticker: Sticker) {
            stickers.value = stickers.value.filterNot { it.id == sticker.id }
        }

        override fun getStickerById(id: String): Flow<Sticker?> =
            stickers.map { current -> current.find { it.id == id } }

        override fun getStickersByPack(packId: String): Flow<List<Sticker>> =
            stickers.map { current ->
                current.filter { it.packId == packId }.sortedBy { it.order }
            }

        override fun recentStickers(limit: Int): Flow<List<Sticker>> =
            stickers.map { current -> current.takeLast(limit).reversed() }
    }

    private fun fixture(): Triple<FakePackDao, FakeStickerDao, PacksViewModel> {
        val packDao = FakePackDao()
        val stickerDao = FakeStickerDao()
        val viewModel = PacksViewModel(StickerRepository(packDao, stickerDao))
        return Triple(packDao, stickerDao, viewModel)
    }

    private fun pack(id: String = "p1") = Pack(
        id = id,
        name = "Reisen",
        emoji = "✈️",
        coverPath = null,
        createdAt = 1000L
    )

    private fun sticker(
        id: String,
        path: String,
        packId: String = "p1",
        order: Int = 0
    ) = Sticker(
        id = id,
        packId = packId,
        filePath = path,
        emoji = "😀",
        order = order
    )

    @Test
    fun packsAreLiveAndComputeProgressFromValidExports() = runTest {
        val validFile = File.createTempFile("sticker", ".webp").apply {
            writeBytes(ByteArray(32))
        }
        try {
            val (packDao, stickerDao, viewModel) = fixture()
            packDao.insert(pack())
            val missing = sticker("missing", validFile.absolutePath + ".missing", order = 1)
            val valid = sticker("valid", validFile.absolutePath, order = 0)
            val emissions = mutableListOf<List<PackListItem>>()

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.packs.toList(emissions)
            }
            runCurrent()

            var current = emissions.last().single()
            assertEquals(0, current.stickerCount)
            assertEquals(0f, current.progress, 0f)
            assertFalse(current.isReady)

            stickerDao.insert(valid)
            stickerDao.insert(missing)
            runCurrent()

            current = emissions.last().single()
            assertEquals(2, current.stickerCount)
            assertEquals(1, current.validStickerCount)
            assertEquals(0.5f, current.progress, 0f)
            assertFalse(current.isReady)

            stickerDao.insert(missing.copy(filePath = validFile.absolutePath))
            runCurrent()

            current = emissions.last().single()
            assertEquals(2, current.validStickerCount)
            assertEquals(1f, current.progress, 0f)
            assertTrue(current.isReady)
        } finally {
            validFile.delete()
        }
    }


    @Test
    fun addStickerToPackPersistsRequiredEmojiAndOrder() = runTest {
        val (packDao, _, viewModel) = fixture()
        packDao.insert(pack())

        viewModel.addStickerToPack("p1", "/tmp/one.webp", " 🎉 ", "s1")
        viewModel.addStickerToPack("p1", "/tmp/two.webp", "😀", "s2")

        val stickers = viewModel.getStickers("p1").first()
        assertEquals(listOf("s1", "s2"), stickers.map { it.id })
        assertEquals(listOf(0, 1), stickers.map { it.order })
        assertEquals("🎉", stickers[0].emoji)
        assertEquals("/tmp/one.webp", stickers[0].filePath)
    }

    @Test
    fun addStickerToPackValidatesPackPathAndEmoji() {
        val (packDao, _, viewModel) = fixture()
        runTest { packDao.insert(pack()) }

        assertThrows(IllegalArgumentException::class.java) {
            runTest { viewModel.addStickerToPack("missing", "/tmp/a.webp", "😀") }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runTest { viewModel.addStickerToPack("p1", " ", "😀") }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runTest { viewModel.addStickerToPack("p1", "/tmp/a.webp", " ") }
        }
    }

    @Test
    fun emojiUpdateAndDeletePersist() = runTest {
        val (packDao, _, viewModel) = fixture()
        packDao.insert(pack())
        val sticker = viewModel.addStickerToPack("p1", "/tmp/a.webp", "😀", "s1")

        viewModel.setStickerEmoji(sticker, " 🎉 ")
        assertEquals("🎉", viewModel.getStickers("p1").first().single().emoji)

        viewModel.deleteSticker(sticker)
        assertTrue(viewModel.getStickers("p1").first().isEmpty())
    }

    @Test
    fun moveStickerSwapsOrderAndHonorsBounds() = runTest {
        val (packDao, _, viewModel) = fixture()
        packDao.insert(pack())
        val first = viewModel.addStickerToPack("p1", "/tmp/1.webp", "😀", "s1")
        viewModel.addStickerToPack("p1", "/tmp/2.webp", "😀", "s2")
        viewModel.addStickerToPack("p1", "/tmp/3.webp", "😀", "s3")

        viewModel.moveSticker(first, 1)

        val reordered = viewModel.getStickers("p1").first()
        assertEquals(listOf("s2", "s1", "s3"), reordered.map { it.id })
        assertEquals(listOf(0, 1, 2), reordered.map { it.order })

        viewModel.moveSticker(reordered.first(), -1)
        assertEquals(listOf("s2", "s1", "s3"), viewModel.getStickers("p1").first().map { it.id })
    }

    @Test
    fun moveStickerRejectsInvalidDirection() {
        val (_, _, viewModel) = fixture()

        assertThrows(IllegalArgumentException::class.java) {
            runTest { viewModel.moveSticker(sticker("s1", "/tmp/a.webp"), 2) }
        }
    }

    @Test
    fun createPackTrimsInputAndPersistsPack() = runTest {
        val (packDao, _, viewModel) = fixture()

        viewModel.createPack("  Mein Pack  ", "  🎉  ")

        val created = packDao.packs.value.single()
        assertEquals("Mein Pack", created.name)
        assertEquals("🎉", created.emoji)
        assertNull(created.coverPath)
        assertTrue(created.id.isNotBlank())
        assertTrue(created.createdAt > 0L)
    }

    @Test
    fun createPackRejectsBlankNameAndEmoji() {
        val (_, _, viewModel) = fixture()

        assertThrows(IllegalArgumentException::class.java) {
            runTest { viewModel.createPack(" ", "🎉") }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runTest { viewModel.createPack("Pack", " ") }
        }
    }

    @Test
    fun validityRequiresExistingNonEmptyFileWithinSizeLimit() {
        val valid = File.createTempFile("valid", ".webp").apply {
            writeBytes(ByteArray(32))
        }
        val empty = File.createTempFile("empty", ".webp")
        val oversized = File.createTempFile("oversized", ".webp").apply {
            writeBytes(ByteArray(StickerSpecs.STATIC_MAX_BYTES + 1))
        }
        try {
            assertTrue(isValidExportedSticker(sticker("valid", valid.absolutePath)))
            assertFalse(isValidExportedSticker(sticker("empty", empty.absolutePath)))
            assertFalse(isValidExportedSticker(sticker("large", oversized.absolutePath)))
            assertFalse(
                isValidExportedSticker(
                    sticker("missing", valid.absolutePath + ".missing")
                )
            )
            assertFalse(isValidExportedSticker(sticker("content", "content://media/1")))
        } finally {
            valid.delete()
            empty.delete()
            oversized.delete()
        }
    }
}
