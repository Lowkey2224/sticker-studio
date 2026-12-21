package com.lowkey.stickerstudio.ui.packs

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.data.Sticker
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PackExportButtonsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyPackDisablesExportsAndShowsInstructions() {
        composeRule.setContent {
            StickerStudioTheme {
                PackExportButtons(pack = pack(), stickers = emptyList())
            }
        }

        composeRule.onNodeWithTag(ExportFolderTestTag).assertIsNotEnabled()
        composeRule.onNodeWithTag(ExportZipTestTag).assertIsNotEnabled()
        composeRule.onAllNodesWithTag(ExportInstructionsTestTag).assertCountEquals(1)
    }

    @Test
    fun stickersEnableFolderAndZipExports() {
        val sticker = Sticker("s1", "p1", "/tmp/s1.webp", "😀", 0)
        composeRule.setContent {
            StickerStudioTheme {
                PackExportButtons(pack = pack(), stickers = listOf(sticker))
            }
        }

        composeRule.onNodeWithTag(ExportFolderTestTag).assertIsEnabled()
        composeRule.onNodeWithTag(ExportZipTestTag).assertIsEnabled()
    }

    private fun pack() = Pack(
        id = "p1",
        name = "My Pack",
        emoji = "🎉",
        coverPath = null,
        createdAt = 1000L
    )
}
