// Run: kotlinc app/src/main/java/com/focusfone/Rules.kt tools/RulesCheck.kt -include-runtime -d /tmp/focusfone-rules.jar && java -jar /tmp/focusfone-rules.jar
package com.focusfone

fun main() {
    val shorts = Rules.playerIds("com.google.android.youtube")
    val reels = Rules.playerIds("com.instagram.android")
    check("com.google.android.youtube:id/reel_recycler" in shorts)
    check("com.google.android.youtube:id/reel_player_page_container" in shorts)
    check("com.instagram.android:id/clips_viewer_view_pager" in reels)
    check(shorts.none { it in reels })
    check("com.google.android.youtube:id/player_view" !in shorts)
    check("com.instagram.android:id/feed_recycler_view" !in reels)
    check(Rules.playerIds("com.facebook.katana").isEmpty())
    check(Rules.validPattern("UUDD"))
    check(!Rules.validPattern("") && !Rules.validPattern("UX"))
    var history = ""
    for (key in "DUUUDD") history = Rules.nextPress(history, key, "UUDD")
    check(history == "UUDD")
    println("Rules checks passed")
}
