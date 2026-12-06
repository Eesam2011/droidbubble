package com.droidbubble.app.sources

import com.droidbubble.app.island.IslandStateManager
import com.droidbubble.app.island.activity.ActivityKind
import com.droidbubble.app.island.activity.LegacySpecMapper
import com.droidbubble.app.model.MediaInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** A8.2: every eligible media session is a store entry; the shown one stays updateMedia's. */
@OptIn(ExperimentalCoroutinesApi::class)
class MediaSessionsSyncTest {

    private val scheduler = TestCoroutineScheduler()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher(scheduler))
        IslandStateManager.resetForTest()
    }

    @After
    fun tearDown() {
        IslandStateManager.resetForTest()
        Dispatchers.resetMain()
    }

    private val spotify = MediaInfo(packageName = "com.spotify.music", title = "Song", artist = "A", isPlaying = true)
    private val youtube = MediaInfo(packageName = "com.google.android.youtube", title = "Video", artist = "B", isPlaying = false)
    private val media get() = IslandStateManager.store.activities.value.values.filter { it.kind == ActivityKind.MEDIA }.map { it.packageName }.toSet()

    @Test
    fun twoSessions_twoEntries_theShownOneUnchanged() {
        IslandStateManager.updateMedia(spotify)
        IslandStateManager.syncMediaSessions(listOf(spotify, youtube))
        assertEquals(setOf("com.spotify.music", "com.google.android.youtube"), media)
        assertEquals("com.spotify.music", IslandStateManager.activeMedia.value?.packageName)
        // YouTube's session ends
        IslandStateManager.syncMediaSessions(listOf(spotify))
        assertEquals(setOf("com.spotify.music"), media)
    }

    @Test
    fun aPausedSession_keepsItsFirstExpiry() {
        val first = LegacySpecMapper.fromMedia(youtube, nowMs = 1_000L)
        val again = LegacySpecMapper.fromMedia(youtube, nowMs = 60_000L, previous = first)
        assertEquals(first.staleAt, again.staleAt)
    }
}
