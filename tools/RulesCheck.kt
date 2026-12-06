// Run: kotlinc app/src/main/java/com/focusfone/Rules.kt tools/RulesCheck.kt -include-runtime -d /tmp/focusfone-rules.jar && java -jar /tmp/focusfone-rules.jar
package com.focusfone

fun main() {
    check(Rules.blocks(Rules.YOUTUBE_PACKAGE, "com.google.android.youtube:id/reel_player_page_container"))
    check(Rules.blocks(Rules.YOUTUBE_PACKAGE, "reel_recycler"))
    check(Rules.blocks(Rules.INSTAGRAM_PACKAGE, "com.instagram.android:id/clips_viewer_view_pager"))

    check(!Rules.blocks(Rules.YOUTUBE_PACKAGE, "com.instagram.android:id/clips_viewer_view_pager"))
    check(!Rules.blocks(Rules.INSTAGRAM_PACKAGE, "com.google.android.youtube:id/reel_recycler"))
    check(!Rules.blocks("com.facebook.katana", "com.facebook.katana:id/reel_player"))
    check(!Rules.blocks(Rules.YOUTUBE_PACKAGE, null))

    println("Rules checks passed")
}
