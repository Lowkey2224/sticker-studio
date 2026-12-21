package com.lowkey.stickerstudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.lowkey.stickerstudio.ui.navigation.StickerStudioApp
import com.lowkey.stickerstudio.ui.theme.StickerStudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StickerStudioTheme {
                StickerStudioApp()
            }
        }
    }
}
