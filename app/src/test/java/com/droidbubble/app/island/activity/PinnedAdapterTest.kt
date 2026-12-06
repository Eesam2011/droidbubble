package com.droidbubble.app.island.activity

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.fixtures.NotificationFixtures
import com.droidbubble.app.island.activity.adapters.AdapterContext
import com.droidbubble.app.island.activity.adapters.AdapterOutcome
import com.droidbubble.app.island.activity.adapters.AdapterRegistry
import com.droidbubble.app.island.activity.adapters.PinnedAdapter
import com.droidbubble.app.island.activity.adapters.SnapshotDetails
import com.droidbubble.app.island.activity.adapters.SnapshotReader
import com.droidbubble.app.model.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A8.1: a pinned channel's ongoing notification is kept as a live activity; unpinned, it's dropped as today. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class PinnedAdapterTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun outcome(name: String, pinned: Set<String>, foreground: String? = null): AdapterOutcome? {
        val f = NotificationFixtures.load(context, name)
        val snapshot = SnapshotReader.read(f.sbn, lowImportance = true, iconName = { null })
        val ctx = AdapterContext(
            IslandSettings(showNotifications = true, pinnedChannels = pinned), foreground, { null },
            { SnapshotDetails("FocusFlow", null, null, null, null) }, { _, raw, _ -> raw },
            nowMs = NotificationFixtures.NOW_MS,
        )
        return AdapterRegistry.adapt(snapshot, ctx)
    }

    private val focus = "ongoing/focus_session_en"
    private val key = PinnedAdapter.channelKey("com.example.focusflow", "session")

    @Test
    fun unpinned_isDroppedAsToday() {
        assertEquals(AdapterOutcome.Drop, outcome(focus, emptySet()))
        // Another channel of the same app doesn't pin this one
        assertEquals(AdapterOutcome.Drop, outcome(focus, setOf(PinnedAdapter.channelKey("com.example.focusflow", "promos"))))
    }

    @Test
    fun pinned_isKeptAsALiveActivity() {
        val post = outcome(focus, setOf(key)) as AdapterOutcome.Post
        assertTrue(post.info.isLiveActivity)
        assertTrue(post.info.isOngoing)
        assertEquals("Focus session", post.info.title)
        assertEquals("End session", post.info.actions.single().title)
    }

    @Test
    fun pinned_staysWhileItsAppIsOnScreen() {
        assertTrue(outcome(focus, setOf(key), foreground = "com.example.focusflow") is AdapterOutcome.Post)
    }

    @Test
    fun pinned_aMessageIsUnchanged() {
        // Not ongoing: the pin adapter doesn't take it, so the legacy rules decide as before
        val name = "message/telegram_en"
        val f = NotificationFixtures.load(context, name)
        val snapshot = SnapshotReader.read(f.sbn, lowImportance = false, iconName = { null })
        assertFalse(PinnedAdapter.accepts(snapshot))
    }

    @Test
    fun channelKey_withoutAChannel_pinsTheApp() {
        assertEquals("com.example.app|", PinnedAdapter.channelKey("com.example.app", null))
        assertFalse(PinnedAdapter.isPinned(emptySet(), "com.example.app", null))
        assertTrue(PinnedAdapter.isPinned(setOf("com.example.app|"), "com.example.app", null))
    }
}
