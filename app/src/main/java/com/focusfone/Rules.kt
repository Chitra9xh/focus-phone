package com.focusfone

internal object Rules {
    const val YOUTUBE_PACKAGE = "com.google.android.youtube"
    const val INSTAGRAM_PACKAGE = "com.instagram.android"

    private val blockingViewIds = mapOf(
        YOUTUBE_PACKAGE to setOf(
            "reel_player_page_container",
            "reel_recycler"
        ),
        INSTAGRAM_PACKAGE to setOf(
            "clips_viewer_view_pager"
        )
    )

    fun blocks(packageName: String, viewIdResourceName: String?): Boolean {
        if (viewIdResourceName.isNullOrEmpty()) return false
        val viewId = viewIdResourceName.substringAfterLast('/')
        return blockingViewIds[packageName]?.contains(viewId) == true
    }
}
