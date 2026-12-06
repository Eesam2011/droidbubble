package com.droidbubble.app.sources

/** The interruption filter as the island understands it. The UI maps each to its own strings. */
enum class DndLevel { Off, Priority, TotalSilence, Alarms }

/**
 * A7.6: interruption filter changes to one glance. The first valid value after [reset] is the
 * baseline (that is what `onListenerConnected` reads), unchanged values are ignored, and
 * `INTERRUPTION_FILTER_UNKNOWN` (0) or any value we do not know is ignored without touching state.
 */
class DndRules {
    /** The last valid level, for publishing into the scene env. Null until one has been seen. */
    var current: DndLevel? = null
        private set

    /** Call when the listener connects or disconnects, so the next value is a baseline again. */
    fun reset() {
        current = null
    }

    /** Feed `getCurrentInterruptionFilter()` at connect and `onInterruptionFilterChanged(int)` after. */
    fun onFilter(filter: Int): DndLevel? {
        val level = levelOf(filter) ?: return null
        val previous = current
        current = level
        return if (previous == null || previous == level) null else level
    }

    companion object {
        // android.service.notification.NotificationListenerService.INTERRUPTION_FILTER_*,
        // checked against the API 36 jar. UNKNOWN is 0.
        private const val ALL = 1
        private const val PRIORITY = 2
        private const val NONE = 3
        private const val ALARMS = 4

        fun levelOf(filter: Int): DndLevel? = when (filter) {
            ALL -> DndLevel.Off
            PRIORITY -> DndLevel.Priority
            NONE -> DndLevel.TotalSilence
            ALARMS -> DndLevel.Alarms
            else -> null
        }
    }
}
