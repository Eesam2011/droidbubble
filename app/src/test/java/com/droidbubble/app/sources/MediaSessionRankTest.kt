package com.droidbubble.app.sources

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A8.2: the 6 rules of `findBestController` (plus the dismiss-on-pause branch), ported as they are.
 * [reference] is a line-by-line copy of the original's control flow, and the exhaustive test checks
 * that [MediaSessionRank.best] picks the same session for every small input.
 */
class MediaSessionRankTest {

    private fun s(pkg: String, playing: Boolean = false, title: Boolean = false) =
        MediaSessionInfo(pkg, playing = playing, paused = !playing, hasTitle = title)

    /** NotificationReceiverService.findBestController, with the controller reduced to the data class. */
    private fun reference(controllers: List<MediaSessionInfo>?, current: String?, dismissOnPause: Boolean): MediaSessionInfo? {
        if (controllers.isNullOrEmpty()) return null
        if (dismissOnPause) {
            val playingWithMeta = controllers.firstOrNull { it.playing && it.hasTitle }
            if (playingWithMeta != null) return playingWithMeta
            return controllers.firstOrNull { it.playing }
        }
        val playingWithMeta = controllers.firstOrNull { it.playing && it.hasTitle }
        if (playingWithMeta != null) return playingWithMeta
        if (current != null) {
            val stillPresent = controllers.firstOrNull { it.packageName == current }
            if (stillPresent != null && stillPresent.playing) return stillPresent
        }
        if (current != null) {
            val stillPresent = controllers.firstOrNull { it.packageName == current }
            if (stillPresent != null && stillPresent.hasTitle) return stillPresent
        }
        val withMeta = controllers.firstOrNull { it.hasTitle }
        if (withMeta != null) return withMeta
        val playing = controllers.firstOrNull { it.playing }
        if (playing != null) return playing
        if (current != null) {
            val stillPresent = controllers.firstOrNull { it.packageName == current }
            if (stillPresent != null) return stillPresent
        }
        return controllers.firstOrNull()
    }

    private fun best(list: List<MediaSessionInfo>, current: String? = null, dismiss: Boolean = false) =
        MediaSessionRank.best(list, current, dismiss)

    @Test
    fun emptyInput() {
        assertTrue(MediaSessionRank.rank(emptyList(), "a", false).isEmpty())
        assertNull(best(emptyList()))
    }

    @Test
    fun rule1_playingWithTitleBeatsEverything() {
        val list = listOf(s("a", title = true), s("cur", playing = true), s("b", playing = true, title = true))
        assertEquals("b", best(list, current = "cur")!!.packageName)
    }

    @Test
    fun rule2_currentStillPlayingBeatsOtherPlaying() {
        val list = listOf(s("a", playing = true), s("cur", playing = true))
        assertEquals("cur", best(list, current = "cur")!!.packageName)
    }

    @Test
    fun rule3_pausedCurrentWithTitleBeatsOtherTitles() {
        val list = listOf(s("a", title = true), s("cur", title = true))
        assertEquals("cur", best(list, current = "cur")!!.packageName)
    }

    @Test
    fun rule4_anyTitleBeatsAPlayingSessionWithoutOne() {
        val list = listOf(s("a", playing = true), s("b", title = true))
        assertEquals("b", best(list)!!.packageName)
    }

    @Test
    fun rule5_playingWithoutTitle() {
        val list = listOf(s("a"), s("b", playing = true))
        assertEquals("b", best(list)!!.packageName)
    }

    @Test
    fun rule6_currentThenFirst() {
        val list = listOf(s("a"), s("cur"))
        assertEquals("cur", best(list, current = "cur")!!.packageName)
        assertEquals("a", best(list)!!.packageName)
        assertEquals("a", best(list, current = "gone")!!.packageName)
    }

    @Test
    fun rankListsEverySessionOnce_headIsTheBest() {
        val list = listOf(s("a"), s("b", title = true), s("c", playing = true, title = true), s("d", playing = true))
        val ranked = MediaSessionRank.rank(list, null, false)
        assertEquals(listOf("c", "b", "d", "a"), ranked.map { it.packageName })
    }

    @Test
    fun ties_keepInputOrder() {
        val list = listOf(s("a", playing = true, title = true), s("b", playing = true, title = true))
        assertEquals(listOf("a", "b"), MediaSessionRank.rank(list, "b", false).map { it.packageName }.take(2))
    }

    @Test
    fun dismissOnPause_listsOnlyPlayingSessions() {
        val list = listOf(s("a", title = true), s("b", playing = true), s("c", playing = true, title = true))
        assertEquals(listOf("c", "b"), MediaSessionRank.rank(list, "a", true).map { it.packageName })
        assertNull(best(listOf(s("a", title = true)), current = "a", dismiss = true))
    }

    @Test
    fun playbackStates() {
        assertTrue(MediaSessionRank.isPlayingState(3))
        assertTrue(MediaSessionRank.isPlayingState(6))
        assertTrue(MediaSessionRank.isPlayingState(4))
        assertTrue(MediaSessionRank.isPlayingState(5))
        for (paused in listOf(0, 1, 2, 7, 8, 9, 10, 11)) assertEquals(false, MediaSessionRank.isPlayingState(paused))
        assertEquals(false, MediaSessionRank.isPlayingState(null))
    }

    @Test
    fun unusedFieldsDoNotChangeTheOrder() {
        val a = MediaSessionInfo("a", playing = false, paused = true, hasTitle = true, lastPlayingMs = 5, candidate = false)
        val b = MediaSessionInfo("b", playing = false, paused = true, hasTitle = true, lastPlayingMs = 999, candidate = true)
        assertEquals("a", best(listOf(a, b))!!.packageName)
    }

    @Test
    fun exhaustivelyMatchesTheOriginalOnSmallInputs() {
        val pkgs = listOf("a", "b", "c")
        val flags = listOf(false to false, false to true, true to false, true to true)
        var checked = 0
        for (n in 0..3) {
            val combos = generateSequence(listOf(emptyList<MediaSessionInfo>())) { acc ->
                acc.flatMap { l -> pkgs.flatMap { p -> flags.map { (pl, t) -> l + s(p, pl, t) } } }
            }.drop(n).first()
            for (list in combos) for (current in listOf(null, "a", "b", "z")) for (dismiss in listOf(false, true)) {
                val expected = reference(list, current, dismiss)
                val ranked = MediaSessionRank.rank(list, current, dismiss)
                // identity, not equality: two equal-looking sessions are told apart by position
                assertTrue("$list $current $dismiss", expected === ranked.firstOrNull() || (expected == null && ranked.isEmpty()))
                assertEquals(ranked.size, ranked.distinctBy { System.identityHashCode(it) }.size)
                if (!dismiss) assertEquals(list.size, ranked.size)
                checked++
            }
        }
        assertTrue(checked > 10_000)
    }
}
