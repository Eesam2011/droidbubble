package com.droidbubble.app.sources

/**
 * A8.2: what the ranking rules read about one media session. The caller fills it from a
 * `MediaController` (the title may fall back to the media notification's title, as
 * `getControllerTitle` does).
 *
 * [paused], [lastPlayingMs] and [candidate] are carried for the tracker (the "paused within 10 min"
 * eligibility of A8.2) and are NOT read by the ranking: the real `findBestController` does not
 * look at them, and this port reproduces it as it is.
 */
data class MediaSessionInfo(
    val packageName: String,
    /** PLAYING, BUFFERING, FAST_FORWARDING or REWINDING; see [MediaSessionRank.isPlayingState]. */
    val playing: Boolean,
    val paused: Boolean = false,
    /** The session has a non-blank title (metadata, or the media notification's). */
    val hasTitle: Boolean,
    val lastPlayingMs: Long = 0L,
    val candidate: Boolean = true,
)

/**
 * A8.2: a pure port of `NotificationReceiverService.findBestController`, kept in the same order.
 * [rank] lists the sessions by the rule that would pick them; its first entry is exactly what the
 * original returns. Sessions that tie on a rule keep the order of the input list, as `firstOrNull`
 * does.
 */
object MediaSessionRank {

    // PlaybackState.STATE_*, copied so this stays pure
    private const val STATE_PLAYING = 3
    private const val STATE_FAST_FORWARDING = 4
    private const val STATE_REWINDING = 5
    private const val STATE_BUFFERING = 6

    /** `isControllerPlayingOrBuffering`: a null state (no playback state) is not playing. */
    fun isPlayingState(state: Int?): Boolean =
        state == STATE_PLAYING || state == STATE_BUFFERING ||
            state == STATE_FAST_FORWARDING || state == STATE_REWINDING

    /**
     * [currentPackage] is the package of `activeMediaController` (null if none).
     * With [dismissOnPause] only playing sessions are listed (playing with a title first), as
     * `dismissMediaOnPause` does; a list without any playing session is empty.
     *
     * Otherwise the rules, in order, each adding its matches that are not listed yet:
     * 1. playing with a title
     * 2. the current package's session, if it is still playing
     * 3. the current package's session, if it has a title
     * 4. any session with a title
     * 5. any playing session
     * 6. the current package's session
     * 7. everything else, in input order
     * Rules 2, 3 and 6 look at the FIRST session of the current package only, as the original does.
     */
    fun rank(sessions: List<MediaSessionInfo>, currentPackage: String?, dismissOnPause: Boolean): List<MediaSessionInfo> {
        if (sessions.isEmpty()) return emptyList()
        val order = LinkedHashSet<Int>()
        fun add(indices: List<Int>) { order.addAll(indices) }
        val all = sessions.indices.toList()

        add(all.filter { sessions[it].playing && sessions[it].hasTitle })
        if (dismissOnPause) {
            add(all.filter { sessions[it].playing })
            return order.map { sessions[it] }
        }
        val current = currentPackage?.let { pkg -> all.firstOrNull { sessions[it].packageName == pkg } }
        if (current != null && sessions[current].playing) add(listOf(current))
        if (current != null && sessions[current].hasTitle) add(listOf(current))
        add(all.filter { sessions[it].hasTitle })
        add(all.filter { sessions[it].playing })
        if (current != null) add(listOf(current))
        add(all)
        return order.map { sessions[it] }
    }

    /** What `findBestController` returns. */
    fun best(sessions: List<MediaSessionInfo>, currentPackage: String?, dismissOnPause: Boolean): MediaSessionInfo? =
        rank(sessions, currentPackage, dismissOnPause).firstOrNull()
}
