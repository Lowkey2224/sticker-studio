package com.lowkey.stickerstudio.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeViewModelTest {

    @Test
    fun canBeCreated() {
        assertNotNull(HomeViewModel())
    }

    @Test
    fun recentStickersAreMockedWithUniqueIds() {
        val viewModel = HomeViewModel()

        assertTrue(viewModel.recentStickers.isNotEmpty())
        assertEquals(
            viewModel.recentStickers.size,
            viewModel.recentStickers.map { it.id }.toSet().size
        )
        assertEquals("mock-cat", viewModel.recentStickers.first().id)
    }
}
