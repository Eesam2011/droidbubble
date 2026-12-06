package com.droidbubble.app.island.scene

import com.droidbubble.app.island.activity.ActivityId
import com.droidbubble.app.island.activity.ArbiterInput
import com.droidbubble.app.island.activity.Arbitration
import com.droidbubble.app.island.activity.LegacySpecMapper
import com.droidbubble.app.island.activity.LiveActivitySpec
import com.droidbubble.app.island.activity.Peek
import com.droidbubble.app.island.activity.arbitrate
import com.droidbubble.app.island.activity.bucketOrderOf
import com.droidbubble.app.island.activity.legacyPriority
import com.droidbubble.app.model.IslandPriority
import com.droidbubble.app.model.IslandSettings

/** Which of the old single slots passed the scene's visibility rules (settings, app on screen). */
data class VisibleSlots(
    val notification: Boolean,
    val progress: Boolean,
    val media: Boolean,
    val recording: Boolean,
    val flashlight: Boolean,
)

/**
 * A2.2: the activities the scene can show, as specs, ranked by the tiered arbiter (A2.1) instead
 * of the old walk over the drag order. Visibility (the show* settings, the app on screen) is
 * applied before, by the scene, so the arbiter sees only what may show.
 *
 * Until A1.9 the view still draws one notification and one download, so the arbiter ranks those
 * slots, not every activity in the store.
 */
fun arbitrateSlots(inputs: IslandInputs, settings: IslandSettings, visible: VisibleSlots): Arbitration {
    val specs = buildList<LiveActivitySpec> {
        if (visible.notification) inputs.notification?.let { add(LegacySpecMapper.fromNotification(it)) }
        if (visible.progress) inputs.progress?.let { add(LegacySpecMapper.fromProgress(it)) }
        if (visible.media) inputs.media?.let { add(LegacySpecMapper.fromMedia(it, nowMs = 0L)) }
        if (visible.recording) add(LegacySpecMapper.fromRecording(inputs.recording, nowMs = 0L))
        if (visible.flashlight) add(LegacySpecMapper.fromTorch(1, 4, nowMs = 0L))
    }
    return arbitrate(
        ArbiterInput(
            activities = specs,
            // Stale media and expired glances are already filtered by their sources
            now = 0L,
            bucketOrder = bucketOrderOf(settings.featurePriorities),
            priorityApps = settings.priorityApps,
            // A2.3: a message popping in peeks into the secondary place; it never takes primary
            // from something ongoing (the tiers already rank it after them)
            peek = inputs.notification
                ?.takeIf { visible.notification && inputs.isPopIn }
                ?.let { Peek(ActivityId.notification(it.key), untilMs = Long.MAX_VALUE) },
        )
    )
}

/** A2.2: the old buckets, primary first, as the arbiter ranks them. */
fun Arbitration.priorities(): List<IslandPriority> = ranked.map { it.legacyPriority }
