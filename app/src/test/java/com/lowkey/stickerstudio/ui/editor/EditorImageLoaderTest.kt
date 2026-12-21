@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.lowkey.stickerstudio.ui.editor

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import androidx.test.core.app.ApplicationProvider
import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.data.PackDao
import com.lowkey.stickerstudio.data.Sticker
import com.lowkey.stickerstudio.data.StickerDao
import com.lowkey.stickerstudio.data.StickerRepository
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditorImageLoaderTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var stickerDao: FakeStickerDao
    private lateinit var repository: StickerRepository

    @Before
    fun setUp() {
        stickerDao = FakeStickerDao()
        repository = StickerRepository(FakePackDao(), stickerDao)
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsPickedFileAndRoomSticker() = runTest {
        val file = File.createTempFile("editor-image", ".png")
        try {
            file.outputStream().use {
                Bitmap.createBitmap(3, 2, Bitmap.Config.ARGB_8888)
                    .compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            stickerDao.insert(Sticker("s1", "p1", file.absolutePath, "😀", 0))

            val picked = loadEditorBitmap(context, repository, Uri.fromFile(file).toString())
            val stored = loadEditorBitmap(context, repository, "s1")

            assertEquals(3, picked?.width)
            assertEquals(2, picked?.height)
            assertEquals(3, stored?.width)
            assertEquals(2, stored?.height)
            assertNull(loadEditorBitmap(context, repository, "missing"))
        } finally {
            file.delete()
        }
    }

    @Test
    fun viewModelLoadsInitialBitmapFromInjectedLoader() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val expected = Bitmap.createBitmap(4, 5, Bitmap.Config.ARGB_8888).asImageBitmap()
        val viewModel = EditorViewModel(initialBitmapLoader = { expected })

        advanceUntilIdle()

        assertEquals(expected, viewModel.state.value.baseBitmap)
    }

    private class FakePackDao : PackDao {
        override suspend fun insert(pack: Pack) = Unit
        override suspend fun update(pack: Pack) = Unit
        override suspend fun delete(pack: Pack) = Unit
        override fun getAllPacks(): Flow<List<Pack>> = MutableStateFlow(emptyList())
        override fun getPackById(id: String): Flow<Pack?> = MutableStateFlow(null)
    }

    private class FakeStickerDao : StickerDao {
        private val stickers = MutableStateFlow<List<Sticker>>(emptyList())

        override suspend fun insert(sticker: Sticker) {
            stickers.value = stickers.value.filterNot { it.id == sticker.id } + sticker
        }

        override suspend fun update(sticker: Sticker) = insert(sticker)
        override suspend fun delete(sticker: Sticker) {
            stickers.value = stickers.value.filterNot { it.id == sticker.id }
        }

        override fun getStickerById(id: String): Flow<Sticker?> =
            stickers.map { items -> items.find { it.id == id } }

        override fun getStickersByPack(packId: String): Flow<List<Sticker>> =
            stickers.map { items -> items.filter { it.packId == packId } }

        override fun recentStickers(limit: Int): Flow<List<Sticker>> =
            stickers.map { items -> items.takeLast(limit).reversed() }
    }
}
