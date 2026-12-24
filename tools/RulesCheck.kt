// Run: kotlinc app/src/main/java/com/focusfone/Rules.kt app/src/main/java/com/focusfone/Access.kt tools/RulesCheck.kt -include-runtime -d /tmp/focusfone-rules.jar && java -jar /tmp/focusfone-rules.jar
package com.focusfone

import java.time.ZonedDateTime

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
    val windows = "12:00-12:30, 23:30-00:15"
    fun remaining(time: String) = Access.remaining(windows, ZonedDateTime.parse("2026-12-23T${time}Z"))
    check(Access.valid(windows))
    check(!Access.valid("09:00-09:05"))
    check(!Access.valid("24:00-00:30"))
    check(!Access.valid("23:30-00:30, 00:00-00:45"))
    check(remaining("12:00") == 30 * 60_000L)
    check(remaining("12:25") == Access.WAIT_MS)
    check(remaining("12:30") == 0L)
    check(remaining("23:55") == 20 * 60_000L)
    check(remaining("00:01") == 14 * 60_000L)
    check(Access.sessionEnd(0, 1_800_000, 10) == 900_000L)
    check(Access.sessionEnd(0, 480_000, 10) == 480_000L)
    check(!Access.allowed(299_999, 0, 600_000))
    check(Access.allowed(300_000, 0, 600_000))
    check(!Access.allowed(600_000, 0, 600_000))
    val verifier = Access.create("example".toCharArray())
    check(Access.matches("example".toCharArray(), verifier))
    check(!Access.matches("wrong".toCharArray(), verifier))
    check(Rules.validPattern("UUDD"))
    check(!Rules.validPattern("") && !Rules.validPattern("UX"))
    var history = ""
    for (key in "DUUUDD") history = Rules.nextPress(history, key, "UUDD")
    check(history == "UUDD")
    println("Rules checks passed")
}
