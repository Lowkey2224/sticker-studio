package com.lowkey.stickerstudio.ui.editor

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.lowkey.stickerstudio.data.Pack
import com.lowkey.stickerstudio.ui.packs.PackListItem
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExportBottomSheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun exportToolShowsWebpDimensionsSizeAndEnabledSave() {
        val viewModel = EditorViewModel()
        viewModel.setBaseBitmap(
            Bitmap.createBitmap(32, 16, Bitmap.Config.ARGB_8888).asImageBitmap()
        )
        composeRule.setContent {
            StickerStudioTheme {
                ExportTool(viewModel)
            }
        }

        composeRule.onNodeWithTag(ExportToolTestTag).performClick()

        composeRule.onAllNodesWithText("Format WEBP · 512×256 px").assertCountEquals(1)
        composeRule.onAllNodesWithTag(ExportSizeTestTag).assertCountEquals(1)
        composeRule.onNodeWithTag(ExportSaveTestTag).assertIsEnabled()
    }

    @Test
    fun exportToolIsDisabledWithoutContent() {
        composeRule.setContent {
            StickerStudioTheme {
                ExportTool(EditorViewModel())
            }
        }

        composeRule.onNodeWithTag(ExportToolTestTag).assertIsNotEnabled()
    }


    @Test
    fun exportSheetOffersPackAndRequiresEmoji() {
        val pack = Pack("p1", "Reisen", "✈️", null, 1000L)
        val packs = listOf(PackListItem(pack, stickerCount = 0, validStickerCount = 0))
        val state = EditorState(
            baseBitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).asImageBitmap()
        )
        composeRule.setContent {
            StickerStudioTheme {
                ExportBottomSheet(
                    state = state,
                    onDismissRequest = {},
                    packs = packs
                )
            }
        }

        composeRule.onAllNodesWithText("In Paket aufnehmen").assertCountEquals(1)
        composeRule.onAllNodesWithTag(exportPackTestTag("p1")).assertCountEquals(1)
        composeRule.onNodeWithTag(ExportPackEmojiTestTag).performTextClearance()
        composeRule.onNodeWithTag(ExportSaveTestTag).assertIsNotEnabled()
        composeRule.onNodeWithTag(ExportPackEmojiTestTag).performTextInput("🎉")
        composeRule.onNodeWithTag(ExportSaveTestTag).assertIsEnabled()
    }

    @Test
    fun overLimitExportShowsWarningAndDisablesSave() {
        val state = EditorState(
            baseBitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
                .apply { eraseColor(Color.WHITE) }
                .asImageBitmap()
        )
        composeRule.setContent {
            StickerStudioTheme {
                ExportBottomSheet(
                    state = state,
                    onDismissRequest = {},
                    maxBytes = 1
                )
            }
        }

        composeRule.onAllNodesWithTag(ExportWarningTestTag).assertCountEquals(1)
        composeRule.onNodeWithTag(ExportSaveTestTag).assertIsNotEnabled()
    }
}
