package com.quicksilver.launcher.model

import androidx.compose.runtime.Immutable

@Immutable
data class MediaState(
    val hasPermission: Boolean = false,
    val hasActiveSession: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val packageName: String? = null
) {
    val tickerLine: String
        get() = when {
            title.isNotBlank() && artist.isNotBlank() -> "$title — $artist"
            title.isNotBlank() -> title
            artist.isNotBlank() -> artist
            else -> "AUDIO ACTIVE"
        }
}
