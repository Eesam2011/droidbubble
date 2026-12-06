package com.droidbubble.app.island.activity.adapters

import com.droidbubble.app.island.activity.LegacySpecMapper
import com.droidbubble.app.model.NotificationInfo

/**
 * A3.2, A3.3, A3.4, A3.6: adapters that read Android's structured signals. Each one lets
 * [LegacyAdapter] decide whether the notification shows at all (its gates stay in one place) and
 * then adds what it reads to the kept notification. An adapter that has nothing to add returns
 * the legacy outcome unchanged, so behaviour only grows.
 */
private fun AdapterOutcome?.enrich(previousSpec: com.droidbubble.app.island.activity.LiveActivitySpec?, f: (NotificationInfo) -> NotificationInfo): AdapterOutcome? {
    if (this !is AdapterOutcome.Post) return this
    val info = f(this.info)
    if (info == this.info) return this
    info.kind
    return AdapterOutcome.Post(info, hasProgress, LegacySpecMapper.fromNotification(info, previousSpec))
}

/** A3.2: CallStyle's video flag, verification line and screening state. */
object CallStyleAdapter : NotificationAdapter {
    override val name = "callstyle"
    override fun accepts(n: NotificationSnapshot) =
        n.category == "call" || n.template?.contains("CallStyle") == true

    override fun adapt(n: NotificationSnapshot, ctx: AdapterContext): AdapterOutcome? =
        LegacyAdapter.adapt(n, ctx).enrich(ctx.previous) { info ->
            if (!info.isCall) return@enrich info
            val state = CallExtras.stateOf(n.callType, n.answerIntent != null, n.declineIntent != null, n.hangUpIntent != null, n.category)
            info.copy(
                callIsVideo = n.callIsVideo,
                callVerificationText = n.verificationText?.trim()?.takeIf { it.isNotEmpty() },
                callScreening = state == CallState.SCREENING,
            )
        }
}

/** A3.6: distance, instruction and ETA, as the app wrote them. */
object NavigationAdapter : NotificationAdapter {
    override val name = "navigation"
    override fun accepts(n: NotificationSnapshot) = NavigationParser.isNavigation(
        n.packageName, n.category, (n.flags and android.app.Notification.FLAG_ONGOING_EVENT) != 0 || n.sbnOngoing,
    )

    override fun adapt(n: NotificationSnapshot, ctx: AdapterContext): AdapterOutcome? =
        LegacyAdapter.adapt(n, ctx).enrich(ctx.previous) { info ->
            val nav = NavigationParser.parse(
                NavigationParser.Input(
                    packageName = n.packageName, category = n.category, ongoing = true,
                    title = n.title, text = n.text, subText = n.subText, shortCriticalText = n.shortCriticalText,
                )
            ) ?: return@enrich info
            if (!com.droidbubble.app.island.IslandFlags.navigationRow) return@enrich info.copy(navigation = nav)
            // A3.6 (switched): a live tracking row: the turn arrow (the app's large icon), the
            // instruction, the ETA, and the distance (or the app's chip) on the compact side
            info.copy(
                navigation = nav,
                title = nav.instruction ?: info.title,
                text = nav.etaText ?: "",
                shortCriticalText = nav.chipText ?: info.shortCriticalText,
                isPromoted = true,
            )
        }
}

/**
 * A3.3 + A3.4: a Live Update's `when` countdown (when it has no shortCriticalText) and its
 * ProgressStyle journey. Promotion stays exactly as LegacyAdapter reads it (the platform flag, or
 * ProgressStyle + ongoing): applying LiveUpdateRules.isPromoted's exclusions (colorized, custom
 * view, group summary) would change what some apps show today, so it waits for the owner.
 */
object LiveUpdateAdapter : NotificationAdapter {
    override val name = "liveupdate"
    override fun accepts(n: NotificationSnapshot) =
        n.journey != null || (n.sdk >= 36 && (n.flags and LiveUpdateRules.FLAG_PROMOTED_ONGOING) != 0) ||
            n.template?.contains("ProgressStyle") == true

    override fun adapt(n: NotificationSnapshot, ctx: AdapterContext): AdapterOutcome? =
        LegacyAdapter.adapt(n, ctx).enrich(ctx.previous) { info ->
            val chip = LiveUpdateRules.chooseChip(
                n.shortCriticalText, n.whenMs, n.showWhen, n.showChronometer, ctx.nowMs,
                info.progress, info.maxProgress, info.isIndeterminate,
            )
            info.copy(
                chipMinutes = (chip as? LiveUpdateRules.Chip.Minutes)?.minutes,
                journey = n.journey,
            )
        }
}
