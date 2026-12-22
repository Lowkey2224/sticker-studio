package com.lowkey.stickerstudio.ui.settings

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun savingTokenUsesCallbackAndClearsInputOnSuccess() {
        var saved: String? = null
        composeRule.setContent {
            StickerStudioTheme {
                SettingsScreen(
                    state = SettingsUiState(),
                    onSaveToken = {
                        saved = it
                        true
                    }
                )
            }
        }

        composeRule.onNodeWithTag(BotTokenInputTestTag).performTextInput("secret")
        composeRule.onNodeWithTag(SaveBotTokenTestTag).performClick()

        assertEquals("secret", saved)
        composeRule.onNodeWithTag(BotTokenInputTestTag).assertTextEquals("")
    }

    @Test
    fun ownerIdUsesCallbackAndCanBeCleared() {
        var saved: String? = null
        var cleared = false
        composeRule.setContent {
            StickerStudioTheme {
                SettingsScreen(
                    state = SettingsUiState(ownerUserIdConfigured = true),
                    onSaveOwnerUserId = {
                        saved = it
                        true
                    },
                    onClearOwnerUserId = { cleared = true }
                )
            }
        }

        composeRule.onNodeWithTag(OwnerUserIdInputTestTag)
            .performScrollTo()
            .performTextInput("123456789")
        composeRule.onNodeWithTag(SaveOwnerUserIdTestTag).performScrollTo().performClick()
        assertEquals("123456789", saved)
        composeRule.onNodeWithTag(OwnerUserIdInputTestTag).assertTextEquals("")
        composeRule.onNodeWithTag(OwnerUserIdConfiguredTestTag).assertExists()
        composeRule.onNodeWithTag(ClearOwnerUserIdTestTag).performScrollTo().performClick()
        assertTrue(cleared)
    }

    @Test
    fun failedSaveKeepsInputAndConfiguredTokenCanBeCleared() {
        var cleared = false
        composeRule.setContent {
            StickerStudioTheme {
                SettingsScreen(
                    state = SettingsUiState(
                        tokenConfigured = true,
                        message = "Fehler",
                        isError = true
                    ),
                    onSaveToken = { false },
                    onClearToken = { cleared = true }
                )
            }
        }

        composeRule.onNodeWithTag(BotTokenInputTestTag).performTextInput("bad")
        composeRule.onNodeWithTag(SaveBotTokenTestTag).performClick()
        composeRule.onNodeWithTag(BotTokenInputTestTag).assertTextEquals("bad")
        composeRule.onNodeWithTag(TokenConfiguredTestTag).assertExists()
        composeRule.onNodeWithTag(SettingsMessageTestTag).assertTextEquals("Fehler")
        composeRule.onNodeWithTag(ClearBotTokenTestTag).performClick()
        assertTrue(cleared)
    }
}
