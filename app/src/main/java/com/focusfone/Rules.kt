package com.focusfone

internal object Rules {
    const val YOUTUBE_PACKAGE = "com.google.android.youtube"
    const val INSTAGRAM_PACKAGE = "com.instagram.android"

    private val players = mapOf(
        YOUTUBE_PACKAGE to listOf(
            "$YOUTUBE_PACKAGE:id/reel_recycler",
            "$YOUTUBE_PACKAGE:id/reel_player_page_container"
        ),
        INSTAGRAM_PACKAGE to listOf(
            "$INSTAGRAM_PACKAGE:id/clips_viewer_view_pager"
        )
    )

    fun playerIds(packageName: String) = players[packageName].orEmpty()

    fun validPattern(pattern: String) = pattern.isNotEmpty() && pattern.all { it == 'U' || it == 'D' }

    fun nextPress(history: String, key: Char, pattern: String) = (history + key).takeLast(pattern.length)
}
