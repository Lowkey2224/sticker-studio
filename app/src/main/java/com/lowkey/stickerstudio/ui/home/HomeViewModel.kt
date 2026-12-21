package com.lowkey.stickerstudio.ui.home

import androidx.lifecycle.ViewModel

data class RecentSticker(
    val id: String,
    val name: String,
    val emoji: String
)

class HomeViewModel : ViewModel() {
    val recentStickers = listOf(
        RecentSticker("mock-cat", "Katze", "🐱"),
        RecentSticker("mock-party", "Party", "🎉"),
        RecentSticker("mock-dog", "Hund", "🐶"),
        RecentSticker("mock-love", "Liebe", "😍")
    )
}
