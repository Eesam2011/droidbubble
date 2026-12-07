package com.droidbubble.app.island

import com.droidbubble.app.island.icon.IconEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import com.droidbubble.app.island.icon.iconEffect
import com.droidbubble.app.island.icon.DynamicIcon
import com.droidbubble.app.island.icon.MorphGlyph
import com.droidbubble.app.island.icon.MorphIcon
import com.droidbubble.app.island.icon.MorphShapes
import com.droidbubble.app.island.motion.LocalIslandMotion
import com.droidbubble.app.island.motion.MotionTween
import com.droidbubble.app.island.motion.MotionTier
import androidx.compose.foundation.Canvas
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.em
import kotlin.math.roundToInt
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import com.droidbubble.app.model.NotificationAction
import com.droidbubble.app.model.NotificationInfo
import com.droidbubble.app.model.parseTimerTextMillis
import androidx.compose.foundation.Image
import androidx.compose.runtime.State
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Which native live-activity design a notification gets (or NONE for the regular card). */
enum class LiveActivityKind { CALL, ALERT, RECORDING, TIMER, STOPWATCH, ALARM, TRACKING, SPORTS, NONE }

// Substrings of package names. Generic words catch most apps; the explicit OEM names below are
// the ones whose package doesn't contain an obvious word (vivo "bbkclock", ColorOS "alarmclock"...)
private val RECORDER_PACKAGE_HINTS = listOf(
    "recorder", "soundrecord", "voicerecord", "audiorecord", "voicenote", "voicememo", "dictaphone", "voice_record",
    "recordings", "smartrecord"
)
private val KNOWN_RECORDER_PACKAGES = setOf(
    "com.android.soundrecorder",        // Xiaomi / Redmi / POCO (MIUI, HyperOS), AOSP
    "com.miui.soundrecorder",
    "com.oneplus.soundrecorder",        // OnePlus (OxygenOS)
    "com.coloros.soundrecorder",        // Oppo / Realme (ColorOS)
    "com.oplus.soundrecorder",
    "com.realme.soundrecorder",
    "com.android.bbksoundrecorder",     // vivo / iQOO
    "com.vivo.soundrecorder",
    "com.huawei.soundrecorder",
    "com.hihonor.soundrecorder",
    "com.motorola.audiorecorder",
    "com.asus.soundrecorder",
    "com.sec.android.app.voicenote",    // Samsung
    "com.google.android.apps.recorder"  // Pixel
)
private val CLOCK_PACKAGE_HINTS = listOf("deskclock", "clockpackage", "alarmclock", ".clock", "timer", "bbkclock", "worldclock")
private val KNOWN_CLOCK_PACKAGES = setOf(
    "com.android.deskclock",            // Xiaomi / AOSP
    "com.google.android.deskclock",     // Pixel / Google Clock
    "com.oneplus.deskclock",            // OnePlus
    "com.coloros.alarmclock",           // Oppo / Realme
    "com.oplus.alarmclock",
    "com.android.bbkclock",             // vivo
    "com.huawei.deskclock",
    "com.hihonor.deskclock",
    "com.sec.android.app.clockpackage", // Samsung
    "com.asus.deskclock"
)
private val TRACKING_PACKAGE_HINTS = listOf(
    // rides
    "uber", "lyft", "careem", "bolt", "didi", "olacabs", "grab", "rapido", "indriver", "cabify", "freenow",
    "yandex.taxi", "gojek", "blablacar",
    // food / grocery delivery
    "doordash", "deliveroo", "talabat", "swiggy", "zomato", "instacart", "glovo", "wolt", "hungerstation",
    "jahez", "keeta", "postmates", "grubhub", "foodpanda", "justeat", "menulog",
    // flights
    "flightradar", "flighty", "tripit", "flightaware", "emirates", "qatarairways", "etihad", "saudia",
    "flydubai", "ryanair", "easyjet", "lufthansa", "turkishairlines", "britishairways", "delta", "united",
    "aa.android", "airfrance", "klm", "wizzair", "airasia",
    // parcels
    "parcel", "aftership", "17track"
)
private val SPORTS_PACKAGE_HINTS = listOf(
    "espn", "fotmob", "mobilefootball", "onefootball", "sofascore", "livescore", "thescore", "sportacular",
    "bbc.sport", "forzafootball", "365scores", "scores365", "flashscore", "cricbuzz", "cricinfo", "nba", "nfl",
    "mlb", "premierleague", "uefa", "fifa"
)
// A4.2: explicit boundaries and [0-9] (after Digits.normalizeDigits), never \b or \d, so the
// JVM and Android's ICU regex agree on non-Latin text
private val PAUSE_RESUME_REGEX = Regex("""(?<![\p{L}\p{N}])(pause|resume|continue|play|start)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
private val RESUME_REGEX = Regex("""(?<![\p{L}\p{N}])(resume|continue|play|start)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
private val STOP_REGEX = Regex("""(?<![\p{L}\p{N}])(stop|end|finish|save|done|cancel|delete|dismiss|reset|discard|hang up)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
private val ALERT_STOP_REGEX = Regex("""(?<![\p{L}\p{N}])(stop|dismiss|turn off|cancel|done)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
private val ALERT_EXTRA_REGEX = Regex("""(\+\s?[0-9]|(?<![\p{L}\p{N}])add(?![\p{L}\p{N}])|(?<![\p{L}\p{N}])snooze(?![\p{L}\p{N}])|(?<![\p{L}\p{N}])minute|(?<![\p{L}\p{N}])min(?![\p{L}\p{N}]))""", RegexOption.IGNORE_CASE)
private val CLOCK_TIME_REGEX = Regex("""(?<![\p{L}\p{N}])[0-9]{1,2}:[0-9]{2}(\s?[AaPp]\.?[Mm]\.?)?""")
private val ETA_REGEX = Regex("""(?<![\p{L}\p{N}])([0-9]{1,3})\s?(min|mins|minutes)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
// "Arsenal 2 - 1 Chelsea", "ARS 2–1 CHE", "Lakers 98 : 101 Celtics" (a colon only from a sports app)
private val SCORE_REGEX = Regex("""^\s*(.+?)\s+([0-9]{1,3})\s*([-–—:])\s*([0-9]{1,3})\s+(.+?)\s*$""")
// A clock time, not a score: "10:45 PM", "10:30 p.m.", "18:00 h"
private val TIME_SUFFIX_REGEX = Regex("""^(a\.?m\b\.?|p\.?m\b\.?|h\b)""", RegexOption.IGNORE_CASE)
// Words that sit next to a time, never a team: "Arrive at 10-11", "Boarding until 10-30 gate B"
private val NOT_A_TEAM = setOf("at", "by", "from", "until", "gate")

private fun String.hasAny(hints: List<String>) = hints.any { it in this }

fun isRecorderPackage(packageName: String): Boolean {
    val pkg = packageName.lowercase()
    return pkg in KNOWN_RECORDER_PACKAGES || pkg.hasAny(RECORDER_PACKAGE_HINTS)
}

fun isClockPackage(packageName: String): Boolean {
    val pkg = packageName.lowercase()
    return pkg in KNOWN_CLOCK_PACKAGES || pkg.hasAny(CLOCK_PACKAGE_HINTS)
}

/** Clock (timer / stopwatch / alarm) or voice-recorder app, judged by package name. */
fun isClockOrRecorderPackage(packageName: String): Boolean = isRecorderPackage(packageName) || isClockPackage(packageName)

/** Ride-share, delivery, flight or parcel tracking app, judged by package name. */
fun isTrackingPackage(packageName: String): Boolean = packageName.lowercase().hasAny(TRACKING_PACKAGE_HINTS)

/** Live-score app, judged by package name. (The Google app is not one: B4.1.) */
fun isSportsPackage(packageName: String): Boolean = packageName.lowercase().hasAny(SPORTS_PACKAGE_HINTS)

/** A parsed live score. */
data class LiveScore(val home: String, val homeScore: String, val awayScore: String, val away: String, val status: String?)

fun parseLiveScore(n: NotificationInfo): LiveScore? {
    val colonOk = isSportsPackage(n.packageName)
    val title = com.droidbubble.app.island.activity.text.Digits.normalizeDigits(n.title)
    val text = com.droidbubble.app.island.activity.text.Digits.normalizeDigits(n.text)
    return matchScore(title, colonOk, status = text) ?: matchScore(text, colonOk, status = title)
}

/**
 * B4.1: a score is "team N - M team". The separator is a hyphen or a dash; a colon only from a
 * sports app, and never before AM / PM / h. Both teams need a letter, and a word that sits next to
 * a time ("at", "by", "from", "until", "gate") can't border the numbers.
 */
private fun matchScore(line: String, colonOk: Boolean, status: String): LiveScore? {
    val m = SCORE_REGEX.matchEntire(line) ?: return null
    val (home, x, sep, y, away) = m.destructured
    if (sep == ":" && !colonOk) return null
    if (TIME_SUFFIX_REGEX.containsMatchIn(away.trimStart())) return null
    if (home.none(Char::isLetter) || away.none(Char::isLetter)) return null
    val homeEdge = home.trim().substringAfterLast(' ').lowercase()
    val awayEdge = away.trim().substringBefore(' ').lowercase()
    if (homeEdge in NOT_A_TEAM || awayEdge in NOT_A_TEAM) return null
    return LiveScore(home.trim(), x, y, away.trim(), status.takeIf { it.isNotBlank() })
}

/** Wall-clock time an alarm is set for, as printed ("7:00 AM"). */
fun alarmTimeText(n: NotificationInfo): String? =
    CLOCK_TIME_REGEX.find(com.droidbubble.app.island.activity.text.Digits.normalizeDigits(n.text))?.value
        ?: CLOCK_TIME_REGEX.find(com.droidbubble.app.island.activity.text.Digits.normalizeDigits(n.title))?.value

private val MERIDIEM_REGEX = Regex("""\s?[AaPp]\.?[Mm]\.?$""")

/**
 * The alarm time as the island shows it, without AM / PM ("7:00"): an alarm is always the next
 * one, so the half of the day goes without saying (owner). Speech keeps [alarmTimeText].
 */
fun alarmTimeShown(n: NotificationInfo): String? = alarmTimeText(n)?.replace(MERIDIEM_REGEX, "")

/** Short status for a ride / delivery / flight: the app's own chip, an ETA, or the progress. */
fun trackingChipText(n: NotificationInfo): String? =
    n.shortCriticalText?.takeIf { it.isNotBlank() }
        ?: ETA_REGEX.find(com.droidbubble.app.island.activity.text.Digits.normalizeDigits(n.title))?.let { "${it.groupValues[1]} min" }
        ?: ETA_REGEX.find(com.droidbubble.app.island.activity.text.Digits.normalizeDigits(n.text))?.let { "${it.groupValues[1]} min" }
        ?: n.chipMinutes?.takeIf { IslandFlags.liveUpdateMinutes }?.let(::formatMinutes)
        ?: n.progressFraction.takeIf { n.maxProgress > 0 && n.progress >= 0 }?.let { "${(it * 100).toInt()}%" }

/** A3.3: "5 min" in the phone's language (ICU MeasureFormat), never a hard-coded unit. */
internal fun formatMinutes(minutes: Int): String? = runCatching {
    android.icu.text.MeasureFormat.getInstance(java.util.Locale.getDefault(), android.icu.text.MeasureFormat.FormatWidth.SHORT)
        .format(android.icu.util.Measure(minutes, android.icu.util.MeasureUnit.MINUTE))
}.getOrNull()

/** Whether a ringing alert is an expired timer (vs an alarm). */
fun isTimerAlert(n: NotificationInfo): Boolean {
    val words = "${n.title} ${n.text}".lowercase()
    return "timer" in words || "time's up" in words || "time’s up" in words || "time is up" in words ||
        com.droidbubble.app.island.activity.controls.LocaleTables.has(com.droidbubble.app.island.activity.controls.LocaleTables.StateWord.TIMES_UP, words) || com.droidbubble.app.island.activity.controls.LocaleTables.has(com.droidbubble.app.island.activity.controls.LocaleTables.StateWord.TIMER, words)
}

/** A1.1: counts classifier runs, so a test (or a debugger) can check it runs once per post. */
object LiveActivityKindStats {
    val calls = java.util.concurrent.atomic.AtomicInteger()
}

/** Buttons of a ringing alert: Stop / Dismiss, and +1:00 / Snooze. */
data class AlertControls(val stop: NotificationAction?, val extra: NotificationAction?)

fun alertControls(n: NotificationInfo): AlertControls {
    val extra = n.actions.firstOrNull { roleOf(it, n) in ALERT_EXTRA_ROLES }
        ?: n.actions.firstOrNull { ALERT_EXTRA_REGEX.containsMatchIn(it.title) }
    val stop = n.actions.firstOrNull { it !== extra && roleOf(it, n) in ALERT_STOP_ROLES }
        ?: n.actions.firstOrNull { it !== extra && ALERT_STOP_REGEX.containsMatchIn(it.title) }
        ?: n.actions.firstOrNull { it !== extra }
    return AlertControls(stop, extra)
}

/**
 * Picks the native design for [n]: calls, alerts, voice recorders, timers, stopwatches, alarms,
 * rides / deliveries / flights and live scores get their own cards (like iOS live activities);
 * everything else uses the regular notification card.
 *
 * A1.1: read `n.kind` instead ([NotificationInfo.kind]), which runs this once per instance. It
 * stays public for LiveActivityKindTest and the fixture tests.
 */
fun liveActivityKind(n: NotificationInfo?): LiveActivityKind {
    if (n == null) return LiveActivityKind.NONE
    LiveActivityKindStats.calls.incrementAndGet()
    if (n.isCall) return LiveActivityKind.CALL
    if (n.isAlert) return LiveActivityKind.ALERT
    val words = "${n.appName} ${n.title} ${n.text}".lowercase()
    val isRecorderApp = isRecorderPackage(n.packageName)
    val isClockApp = isClockPackage(n.packageName) || "clock" in n.appName.lowercase()
    val hasStaticTime = parseTimerTextMillis(n.title) != null || parseTimerTextMillis(n.text) != null
    // Running (live timer), or a paused recorder / timer that is still an ongoing activity
    val isLive = n.liveTimerBaseMs > 0L || (n.isOngoing && (hasStaticTime || isRecorderApp || isClockApp))
    if (isLive) {
        val timed = when {
            !n.liveTimerCountDown && (isRecorderApp || "recording" in words || "recorder" in words ||
            com.droidbubble.app.island.activity.controls.LocaleTables.has(com.droidbubble.app.island.activity.controls.LocaleTables.StateWord.RECORDING, words)) -> LiveActivityKind.RECORDING
            n.liveTimerCountDown -> LiveActivityKind.TIMER
            "stopwatch" in words || n.category == "stopwatch" -> LiveActivityKind.STOPWATCH
            "timer" in words || "time's up" in words || com.droidbubble.app.island.activity.controls.LocaleTables.has(com.droidbubble.app.island.activity.controls.LocaleTables.StateWord.TIMER, words) ||
            com.droidbubble.app.island.activity.controls.LocaleTables.has(com.droidbubble.app.island.activity.controls.LocaleTables.StateWord.TIMES_UP, words) -> LiveActivityKind.TIMER
            isClockApp && ("alarm" in words || "snooz" in words) -> LiveActivityKind.ALARM
            isClockApp -> LiveActivityKind.STOPWATCH
            else -> null
        }
        if (timed != null) return timed
    }
    // Upcoming / snoozed alarm from a clock app
    if (isClockApp && ("alarm" in words || "snooz" in words) && alarmTimeText(n) != null) return LiveActivityKind.ALARM
    // B4.1: a tracking app's live update is tracking before anything parses as a score. A promoted
    // notification from any other app can still be a live score.
    val trackingApp = isTrackingPackage(n.packageName)
    if (trackingApp && (n.isOngoing || n.isPromoted)) return LiveActivityKind.TRACKING
    if ((isSportsPackage(n.packageName) || n.isOngoing || n.isPromoted) && parseLiveScore(n) != null) return LiveActivityKind.SPORTS
    if (n.isPromoted) return LiveActivityKind.TRACKING
    return LiveActivityKind.NONE
}

/**
 * B3.1: the toggle that governs a notification in the island's notification slot. Plain
 * downloads already went to the progress card, so a live activity with a bar counts as LIVE.
 */
fun notificationSlotGate(n: NotificationInfo): com.droidbubble.app.model.NotificationGateKind =
    com.droidbubble.app.model.gateKind(
        isCall = n.isCall,
        isLive = n.isLiveActivity || n.kind != LiveActivityKind.NONE,
        hasProgress = false,
    )

/** Remembers each countdown's full length so the pill can draw how much is left as a ring. */
object CountdownTotals {
    private val totals = HashMap<String, Long>()

    /** Total for [key]; grows when the timer gets more time (+1:00) than it had at the start. */
    @Synchronized
    fun totalFor(key: String, remainingMs: Long): Long {
        if (totals.size > 64) totals.clear()
        val prev = totals[key]
        val total = if (prev == null || remainingMs > prev + 1_500L) remainingMs else prev
        totals[key] = total
        return total.coerceAtLeast(1L)
    }

    /** Tests only: a process singleton, so one test's timer total would leak into the next. */
    @Synchronized
    @androidx.annotation.VisibleForTesting
    fun resetForTest() = totals.clear()
}

/** The notification's own buttons mapped onto the live-activity controls. */
data class LiveActivityControls(
    val pauseResume: NotificationAction?,
    val isPaused: Boolean,
    val stop: NotificationAction?
)

fun liveActivityControls(n: NotificationInfo): LiveActivityControls {
    val pauseResume = n.actions.firstOrNull { roleOf(it, n) in PAUSE_RESUME_ROLES }
        ?: n.actions.firstOrNull { PAUSE_RESUME_REGEX.containsMatchIn(it.title) }
    val stop = n.actions.firstOrNull { it !== pauseResume && roleOf(it, n) in STOP_ROLES }
        ?: n.actions.firstOrNull { it !== pauseResume && STOP_REGEX.containsMatchIn(it.title) }
    val isPaused = (pauseResume != null && (roleOf(pauseResume, n) == com.droidbubble.app.island.activity.controls.ControlRole.RESUME || RESUME_REGEX.containsMatchIn(pauseResume.title))) ||
        n.title.contains("paused", ignoreCase = true) || n.text.contains("paused", ignoreCase = true) ||
        com.droidbubble.app.island.activity.controls.LocaleTables.has(com.droidbubble.app.island.activity.controls.LocaleTables.StateWord.PAUSED, n.title) || com.droidbubble.app.island.activity.controls.LocaleTables.has(com.droidbubble.app.island.activity.controls.LocaleTables.StateWord.PAUSED, n.text)
    return LiveActivityControls(pauseResume, isPaused, stop)
}

/**
 * A4.3: a button's role: what the listener resolved (CallStyle intents, semantic action, icon
 * name, the locale tables), else the locale tables on its title (the Test lab's buttons).
 */
internal fun roleOf(a: NotificationAction, n: NotificationInfo): com.droidbubble.app.island.activity.controls.ControlRole =
    a.role.takeIf { it != com.droidbubble.app.island.activity.controls.ControlRole.UNKNOWN } ?: com.droidbubble.app.island.activity.controls.LocaleTables.match(a.title, n.isCall) ?: com.droidbubble.app.island.activity.controls.ControlRole.UNKNOWN

private val PAUSE_RESUME_ROLES = setOf(com.droidbubble.app.island.activity.controls.ControlRole.PAUSE, com.droidbubble.app.island.activity.controls.ControlRole.RESUME)
private val STOP_ROLES = setOf(com.droidbubble.app.island.activity.controls.ControlRole.STOP, com.droidbubble.app.island.activity.controls.ControlRole.CANCEL, com.droidbubble.app.island.activity.controls.ControlRole.HANG_UP, com.droidbubble.app.island.activity.controls.ControlRole.DISMISS)
private val ALERT_EXTRA_ROLES = setOf(com.droidbubble.app.island.activity.controls.ControlRole.SNOOZE, com.droidbubble.app.island.activity.controls.ControlRole.ADD_TIME)
private val ALERT_STOP_ROLES = setOf(com.droidbubble.app.island.activity.controls.ControlRole.STOP, com.droidbubble.app.island.activity.controls.ControlRole.DISMISS, com.droidbubble.app.island.activity.controls.ControlRole.CANCEL)

object LiveActivityColors {
    // V5.1: the members alias the colour roles; the API is unchanged
    val RecordingRed = IslandTokens.Recording
    val TimerBlue = IslandTokens.Timer
    val StopwatchOrange = IslandTokens.Stopwatch
    val CallGreen = IslandTokens.Success
    val CallRed = IslandTokens.Recording
    val AvatarPlaceholder = IslandTokens.SurfaceDivider

    val AlarmYellow = IslandTokens.Warning
    val TrackingGreen = IslandTokens.Success
    val SportsWhite = IslandTokens.TextBody

    /** Secondary ("glass") controls: a faint white tint that sits on the black island. */
    val Glass: Color get() = Color.White.copy(alpha = if (IslandTokens.highContrast) 0.28f else 0.14f)

    fun accentFor(kind: LiveActivityKind): Color = when (kind) {
        LiveActivityKind.RECORDING -> RecordingRed
        LiveActivityKind.TIMER -> TimerBlue
        LiveActivityKind.STOPWATCH -> StopwatchOrange
        LiveActivityKind.CALL -> CallGreen
        LiveActivityKind.ALERT, LiveActivityKind.ALARM -> AlarmYellow
        LiveActivityKind.TRACKING -> TrackingGreen
        LiveActivityKind.SPORTS -> SportsWhite
        LiveActivityKind.NONE -> IslandTokens.TextBody
    }

    /** Background of a tinted control: the accent at low strength, so its icon in full accent reads clearly. */
    fun tint(accent: Color): Color = accent.copy(alpha = if (IslandTokens.highContrast) 0.34f else 0.22f)
}

/**
 * Layout rules shared by every live-activity card. The idea, borrowed from how the best island
 * designs are built rather than from any one of them:
 *
 * 1. **Concentric**: round things at the ends of a row (avatar, buttons) sit [margin] away from
 *    the edge on every side, and the card's corner radius is `control / 2 + margin`, so their
 *    curves run parallel to the card's. A one-row card is therefore a capsule.
 * 2. **One margin**: the same [margin] on all four sides; [gap] between items in a row.
 * 3. **One hero**: each card has one big value (time, ETA, score) in the activity's accent with
 *    steady-width digits; everything else is small and quiet.
 * 4. **Three button weights**: solid accent for the decisive action (stop, answer, hang up),
 *    tinted accent for the main toggle (pause / resume), glass for cancel / secondary.
 */
class LiveLayout(scale: Float, fontScale: Float = 1f) {
    /** V2.1: margin, control and radius come from the one card geometry. */
    private val geometry = com.droidbubble.app.island.layout.CardGeometry(scale, fontScale)

    val margin = geometry.m
    val gap = geometry.gap

    /** Space between two buttons side by side: wide enough that a finger can't hit both. */
    val buttonGap = (gap * 1.2f).coerceAtLeast(12.dp)

    /** Round controls and avatars: never smaller than the 48dp minimum touch target. */
    val control = geometry.control
    val cornerRadius = geometry.R

    // Text sizes come from IslandType (F4.1). Hero numbers grow with the row, not with the font
    // setting, so they always fit the row.
    private val type = IslandType(scale, fontScale)
    val heroSize = type.hero
    val heroSmallSize = type.heroSmall
    val labelSize = type.secondary
    val titleSize = type.title
    val captionSize = type.caption

    // F4.2: each role's line box, and the hero box that never cuts a rolling digit
    val heroLineHeight = type.heroLineHeight
    val heroSmallLineHeight = type.heroSmallLineHeight
    val labelLineHeight = type.secondaryLineHeight
    val titleLineHeight = type.titleLineHeight
    val captionLineHeight = type.captionLineHeight
    val heroLineHeightStyle = type.heroLineHeightStyle

    /** Height of a card with one row of content. */
    val rowCardHeight = control + margin * 2

    /** Height of the full-island alert: header row plus a row of pill buttons as tall as the controls. */
    val alertCardHeight = control * 2 + gap + margin * 2
}

/** [LiveLayout] for the current card scale and the phone's font size setting. */
@Composable
fun rememberLiveLayout(scale: Float): LiveLayout {
    val fontScale = LocalDensity.current.fontScale
    return remember(scale, fontScale) { LiveLayout(scale, fontScale) }
}

/** Uniform [LiveLayout.margin] on every side. */
private fun Modifier.liveCardPadding(layout: LiveLayout): Modifier = padding(layout.margin)

/** Digits that all take the same width, so a ticking time doesn't wobble. */
private const val TABULAR_NUMBERS = "tnum"

/** Time printed in the notification itself ("12:04"), shown while a recorder / timer is paused. */
fun staticLiveTimeText(n: NotificationInfo): String? =
    (parseTimerTextMillis(n.title) ?: parseTimerTextMillis(n.text))?.let { formatTimerText(it) }

/** Ticking time for a live activity, or the last time it showed while paused. */
@Composable
fun liveActivityTimeText(n: NotificationInfo): String =
    rememberLiveTimerText(n) ?: staticLiveTimeText(n) ?: "--:--"

/** Tighter tracking for big numbers so a time reads as one word, not spaced-out digits. */
private fun numberLetterSpacing(fontSize: TextUnit): TextUnit =
    if (fontSize.isSp && fontSize.value >= 20f) (-0.025).em else (-0.01).em

/**
 * Text for numbers that change in place (times, scores, ETAs). It's laid out once as a whole
 * string, so spacing, kerning and the baseline are exactly those of a normal Text and nothing
 * around it moves. When the value changes, only the characters that changed slide to their new
 * value (up when counting up, down when counting down) and fade, clipped to the text's box; the
 * animation runs in the draw phase, so it costs no recomposition. Long or digit-free text is
 * drawn plainly.
 */
@Composable
fun RollingNumberText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier,
    /** null: roll down when the number gets smaller, up when it grows (D3.1). */
    countDown: Boolean? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    lineHeightStyle: LineHeightStyle? = null,
    /**
     * D3.1: the widest value this text shows ("100%"; digits count as "0"). The text is as wide
     * as that, whatever the current value, so nothing around it moves as it ticks; the value
     * sits in it by [slotAlign].
     */
    slotTemplate: String? = null,
    slotAlign: Alignment.Horizontal = Alignment.End,
    /** null: the tighter number tracking; [TextUnit.Unspecified] keeps the surrounding text's (D3.2). */
    letterSpacing: TextUnit? = null,
    /** Longer text is drawn plainly. A detail line ("12 MB of 40 MB") allows more (D3.2). */
    maxRollLength: Int = 12,
    /**
     * C3.6: what TalkBack reads instead of [text]. Null: a clock ("4:59") reads as a duration
     * ("4 minutes, 59 seconds"); anything else as written.
     */
    spokenText: String? = null,
) {
    val style = rollingNumberStyle(color, fontSize, fontWeight, lineHeight, lineHeightStyle, letterSpacing)
    val resources = androidx.compose.ui.platform.LocalContext.current.resources
    val speaks = LocalNumbersSpoken.current
    val spoken = if (!speaks) null else spokenText ?: remember(text, resources) { spokenClock(resources, text) } ?: text
    if (text.length > maxRollLength || text.none { it.isDigit() }) {
        // Words ("Time's up", "Boarding") that don't fit fade out at their end, like a name in
        // the pill, never "…"
        var overflows by remember(text) { mutableStateOf(false) }
        Text(
            text = text, style = style, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
            onTextLayout = { overflows = it.hasVisualOverflow },
            modifier = when {
                spoken == null -> modifier.clearAndSetSemantics {}
                spoken != text -> modifier.semantics { contentDescription = spoken }
                else -> modifier
            }.fadeEndWhen({ overflows }, FADING_NAME_EDGE)
        )
        return
    }
    val measurer = rememberTextMeasurer(cacheSize = 8)
    val current = remember(text, style) { measurer.measure(text, style, maxLines = 1, softWrap = false) }
    val slotWidth = remember(slotTemplate, style) {
        slotTemplate?.let { measurer.measure(com.droidbubble.app.island.slotTemplate(it), style, maxLines = 1, softWrap = false).size.width } ?: 0
    }

    // The value we're rolling away from, while a roll is running
    var shown by remember { mutableStateOf(text) }
    var previous by remember { mutableStateOf<String?>(null) }
    val motion = LocalIslandMotion.current
    val progress = remember { Animatable(1f) }
    LaunchedEffect(text) {
        if (text == shown) return@LaunchedEffect
        previous = shown
        shown = text
        progress.snapTo(0f)
        // Fixed length, always well inside one tick, so a ticking clock never queues rolls up
        progress.animateTo(1f, motion.tween(MotionTween.ROLL))
        previous = null
    }
    // Until the effect above runs, the new value must start from the old one, not snap in
    val from = if (shown != text) shown else previous
    val fromLayout = remember(from, style) { from?.let { measurer.measure(it, style, maxLines = 1, softWrap = false) } }
    val pending = shown != text

    val w = maxOf(current.size.width, slotWidth)
    val h = current.size.height
    // Where the value sits in a wider slot
    val dx = when (slotAlign) {
        Alignment.Start -> 0f
        Alignment.CenterHorizontally -> (w - current.size.width) / 2f
        else -> (w - current.size.width).toFloat()
    }
    // Old text is lined up on its right edge, where the digits that change sit ("9:59" -> "10:00")
    val fromShift = if (fromLayout != null) (current.size.width - fromLayout.size.width) + dx else 0f
    val down = countDown ?: (from != null && numericValue(text) < numericValue(from))
    // M5 Reduced: the digits cross-fade in place instead of rolling
    val travelFactor = if (motion.tier == MotionTier.REDUCED) 0f else 0.72f
    Spacer(
        modifier = modifier
            .then(if (spoken != null) Modifier.semantics { contentDescription = spoken } else Modifier)
            .layout { measurable, _ ->
                val placeable = measurable.measure(Constraints.fixed(w, h))
                layout(
                    w, h,
                    mapOf(FirstBaseline to current.firstBaseline.roundToInt(), LastBaseline to current.lastBaseline.roundToInt())
                ) { placeable.place(0, 0) }
            }
            .drawBehind {
                val p = if (pending) 0f else progress.value.coerceIn(0f, 1f)
                if (from == null || fromLayout == null || p >= 1f) {
                    drawText(current, topLeft = Offset(dx, 0f))
                    return@drawBehind
                }
                val dir = if (down) -1f else 1f
                val travel = size.height * travelFactor
                // Every character is drawn from the whole-string layout, cut out by its own column,
                // so unchanged characters (the ":" above all) stay on exactly the pixels they had
                // before and after the roll. Re-measuring single glyphs shifted them by the letter
                // spacing and lost kerning, so the ":" visibly jumped while digits rolled.
                fun column(layout: TextLayoutResult, index: Int, shift: Float, dy: Float, alpha: Float) {
                    if (alpha <= 0.002f) return
                    val box = layout.getBoundingBox(index)
                    clipRect(left = box.left + shift, top = 0f, right = box.right + shift, bottom = size.height) {
                        drawText(layout, topLeft = Offset(shift, dy), alpha = alpha)
                    }
                }
                // Vertical clip only: a dropped leading "1" may sit just left of the new, narrower box
                clipRect(left = -size.width, top = 0f, right = size.width * 2f, bottom = size.height) {
                    for (i in text.indices) {
                        val j = from.length - (text.length - i) // compared from the right
                        if (j >= 0 && from[j] == text[i]) {
                            column(current, i, dx, 0f, 1f)
                        } else {
                            column(current, i, dx, (1f - p) * travel * dir, p)
                            if (j >= 0) column(fromLayout, j, fromShift, -p * travel * dir, 1f - p)
                        }
                    }
                    // Characters that dropped off the left ("10:00" -> "9:59")
                    for (j in 0 until (from.length - text.length).coerceAtLeast(0)) {
                        column(fromLayout, j, fromShift, -p * travel * dir, 1f - p)
                    }
                }
            }
    )
}

/**
 * C3.6: a clock ("4:59", "1:02:03", or overtime "-00:12") as TalkBack should say it ("4 minutes,
 * 59 seconds"; "12 seconds over"), or null when [text] isn't a clock.
 */
fun spokenClock(resources: android.content.res.Resources, text: String): String? {
    val over = text.trimStart().startsWith("-")
    val ms = com.droidbubble.app.model.parseTimerTextMillis(text.trim().removePrefix("-")) ?: return null
    val duration = IslandSpeech(resources).spokenDuration(ms)
    return if (over) resources.getString(com.droidbubble.app.R.string.speech_overtime, duration) else duration
}

/** The style [RollingNumberText] draws in, for callers that measure it first. */
@Composable
fun rollingNumberStyle(
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    lineHeight: TextUnit = TextUnit.Unspecified,
    lineHeightStyle: LineHeightStyle? = null,
    letterSpacing: TextUnit? = null,
): TextStyle = LocalTextStyle.current.merge(
    TextStyle(
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontFeatureSettings = TABULAR_NUMBERS,
        letterSpacing = letterSpacing ?: numberLetterSpacing(fontSize),
        lineHeight = lineHeight,
        lineHeightStyle = lineHeightStyle
    )
)

/** The digits of [text] read as one number ("12:04" → 1204), for the roll's direction. */
internal fun numericValue(text: String): Long =
    text.filter { it.isDigit() }.take(18).toLongOrNull() ?: 0L

/** How a round control is filled. See [LiveLayout] rule 4. */
enum class LiveButtonStyle { SOLID, TINTED, GLASS }

/** Round control button used by every live-activity card. */
@Composable
fun LiveRoundButton(
    icon: ImageVector,
    contentDescription: String,
    accent: Color,
    size: Dp,
    style: LiveButtonStyle = LiveButtonStyle.SOLID,
    iconScale: Float = IslandTokens.Glyph.ControlRatio,
    /** I2.1: draw this morph (at its end shape when true) instead of [icon]. */
    morph: Pair<MorphGlyph, Boolean>? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val container = when (style) {
        LiveButtonStyle.SOLID -> accent
        LiveButtonStyle.TINTED -> LiveActivityColors.tint(accent)
        LiveButtonStyle.GLASS -> LiveActivityColors.Glass
    }
    val iconColor = when (style) {
        LiveButtonStyle.TINTED -> accent
        else -> Color.White
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(container)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (morph != null) {
            MorphIcon(morph.first, morph.second, iconColor, contentDescription, size = size * iconScale)
        } else {
            Icon(imageVector = icon, contentDescription = contentDescription, tint = iconColor, modifier = Modifier.size(size * iconScale).opticalCenter(icon))
        }
    }
}

/** Stop button: a rounded white square on a solid accent circle. */
@Composable
private fun StopSquareButton(size: Dp, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.30f)
                .clip(islandShape(size * 0.07f))
                .background(Color.White)
        )
    }
}

/** Small label over a hero value ("Timer", "Recording"), in the accent at reduced strength. */
@Composable
private fun LiveEyebrow(text: String, color: Color, layout: LiveLayout) {
    Text(
        text = text,
        color = color,
        fontSize = layout.labelSize,
        lineHeight = layout.labelLineHeight,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Recorder waveform. While recording it shows the real microphone level as a scrolling history
 * (newest on the right), like a voice-memo app; if the mic level can't be read it falls back to a
 * wobble animation. Frames are only requested while [active] (and the card is on screen), so a
 * paused recording costs nothing.
 */
@Composable
fun LiveWaveform(color: Color, active: Boolean, modifier: Modifier = Modifier, bars: Int = 20, listen: Boolean = true) {
    // A9.1: with IslandFlags.waveformWithoutMic the mic is never opened; the wobble moves while
    // another app records. listen = false (a call): never the mic, the wobble while active
    val withoutMic = com.droidbubble.app.island.IslandFlags.waveformWithoutMic
    MicLevelEffect(active = active && !withoutMic && listen)
    val otherAppRecording by com.droidbubble.app.sources.SystemSignals.micInUse.collectAsState()
    val source = if (!listen) {
        if (active) WaveformSource.MOVING else WaveformSource.STILL
    } else WaveformSourceRule.pick(
        active = active,
        withoutMic = withoutMic,
        micSignalKnown = com.droidbubble.app.island.IslandFlags.systemSources,
        otherAppRecording = otherAppRecording,
        // The real history as soon as the meter runs (flat until the first sound), never the
        // fake wobble for a moment each time a card opens
        micHasSignal = MicLevelMeter.hasSignal || MicLevelMeter.isRunning,
    )
    val useMic = source == WaveformSource.MIC
    val moving = source == WaveformSource.MOVING
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(moving) {
        if (!moving) return@LaunchedEffect
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) {
            withInfiniteAnimationFrameMillis { phase = (it - start) / 1000f }
        }
    }
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val step = size.width / bars
        val stroke = (step * 0.42f).coerceAtLeast(1f)
        val midY = size.height / 2f
        if (useMic) {
            MicLevelMeter.version // redraw on every new sample
            val count = bars.coerceAtMost(MicLevelMeter.HISTORY)
            for (i in 0 until count) {
                val level = MicLevelMeter.levelAt(count - 1 - i)
                val fade = (i + 1f) / count // oldest samples on the left fade out
                val h = (size.height * (0.1f + 0.9f * level)).coerceIn(stroke, size.height)
                val x = step * (i + 0.5f)
                drawLine(
                    color = color.copy(alpha = (0.2f + 0.8f * fade).coerceIn(0f, 1f)),
                    start = Offset(x, midY - h / 2f),
                    end = Offset(x, midY + h / 2f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
            return@Canvas
        }
        for (i in 0 until bars) {
            val x = step * (i + 0.5f)
            val edge = sin(PI * (i + 0.5) / bars).toFloat() // 0 at the ends, 1 in the middle
            val shape = 0.3f + 0.7f * abs(sin(i * 2.17f + 0.4f))
            val wobble = if (moving) 0.55f + 0.45f * sin(phase * (2.4f + (i % 5) * 0.6f) + i * 1.3f) else 0.35f
            val h = (size.height * (0.14f + 0.86f * shape * wobble * (0.45f + 0.55f * edge))).coerceIn(stroke, size.height)
            drawLine(
                color = color.copy(alpha = (0.18f + 0.82f * edge).coerceIn(0f, 1f)),
                start = Offset(x, midY - h / 2f),
                end = Offset(x, midY + h / 2f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Call card: caller photo, app label over the caller's name, red decline and green answer
 * buttons. Once answered, the label becomes the green call timer and a single hang-up stays.
 */
@Composable
fun LiveCallView(notification: NotificationInfo, onCollapse: () -> Unit, scale: Float) {
    val context = LocalContext.current
    val layout = rememberLiveLayout(scale)
    val liveTimer = rememberLiveTimerText(notification)
    val showTimer = !notification.isIncomingCall && liveTimer != null

    Row(
        modifier = Modifier
            .fillMaxSize()
            .liveCardPadding(layout),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotificationAvatar(
            notification = notification,
            size = layout.control,
            showAppBadge = false,
            modifier = Modifier.clickable {
                sendIslandPendingIntent(context, notification.contentIntent)
                onCollapse()
            },
            fallback = {
                Box(Modifier.fillMaxSize().clip(CircleShape).background(LiveActivityColors.AvatarPlaceholder))
            }
        )
        Spacer(modifier = Modifier.width(layout.gap))
        Column(modifier = Modifier.weight(1f)) {
            if (showTimer && liveTimer != null) {
                RollingNumberText(
                    text = liveTimer,
                    color = LiveActivityColors.CallGreen,
                    fontSize = layout.labelSize,
                    lineHeight = layout.labelLineHeight,
                    fontWeight = FontWeight.Medium
                )
            } else {
                val eyebrow = if (IslandFlags.callControls) {
                    notification.callVerificationText ?: if (notification.callScreening) "Screening" else null
                } else null
                LiveEyebrow(eyebrow ?: notification.appName.ifBlank { "Phone" }, IslandTokens.TextSecondary, layout)
            }
            Text(
                text = notification.title,
                color = IslandTokens.TextPrimary,
                fontSize = layout.titleSize,
                lineHeight = layout.titleLineHeight,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
            )
        }
        Spacer(modifier = Modifier.width(layout.gap))
        // A3.2: the app's own speaker button (CallStyle custom action, found by role or title),
        // before hang-up; an app without one gets its mute button there instead
        val sideAction = if (IslandFlags.callControls && !notification.isIncomingCall) {
            notification.actions.firstOrNull {
                it.role == com.droidbubble.app.island.activity.controls.ControlRole.SPEAKER ||
                    it.title.contains("speaker", ignoreCase = true)
            } ?: notification.actions.firstOrNull {
                it.role == com.droidbubble.app.island.activity.controls.ControlRole.MUTE ||
                    it.role == com.droidbubble.app.island.activity.controls.ControlRole.UNMUTE
            }
        } else null
        if (sideAction != null) {
            val isSpeaker = sideAction.role == com.droidbubble.app.island.activity.controls.ControlRole.SPEAKER ||
                sideAction.title.contains("speaker", ignoreCase = true)
            val muteAction = sideAction
            LiveRoundButton(
                icon = if (isSpeaker) IslandIcons.Speaker else IslandIcons.Mic,
                contentDescription = muteAction.title,
                accent = IslandTokens.ControlLight,
                size = layout.control,
                style = LiveButtonStyle.GLASS,
            ) {
                sendIslandPendingIntent(context, muteAction.actionIntent)
                IslandStateManager.onNotificationActionPressed()
            }
            Spacer(modifier = Modifier.width(layout.buttonGap))
        }
        LiveRoundButton(
            icon = IslandIcons.CallEnd,
            contentDescription = if (notification.isIncomingCall) "Decline" else "Hang up",
            accent = LiveActivityColors.CallRed,
            size = layout.control
        ) {
            // No decline intent from the phone app: open its call screen instead of silently failing
            sendIslandPendingIntent(context, notification.declineIntent ?: notification.contentIntent)
            IslandStateManager.dismissCurrentNotification(endingRingingOrAlert = true)
        }
        if (notification.isIncomingCall) {
            Spacer(modifier = Modifier.width(layout.buttonGap))
            // I3.2: the answer button bounces gently every 2.4 s, half a beat after the handset
            // swings. It starts after the second swing, so the card is at rest when it opens
            var answerNudge by remember { mutableIntStateOf(0) }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(CALL_REPEAT_MS + CALL_REPEAT_MS / 2)
                while (true) {
                    answerNudge++
                    kotlinx.coroutines.delay(CALL_REPEAT_MS)
                }
            }
            LiveRoundButton(
                icon = IslandIcons.Call,
                contentDescription = "Answer",
                accent = LiveActivityColors.CallGreen,
                size = layout.control,
                modifier = Modifier.iconEffect(IconEffect.Bounce(), trigger = answerNudge)
            ) {
                sendIslandPendingIntent(context, notification.answerIntent)
                onCollapse()
            }
        }
    }
}

/** Voice / screen recorder card: big red time, live waveform, pause / resume and stop. */
@Composable
fun LiveRecordingRow(
    timeText: String,
    isPaused: Boolean,
    scale: Float,
    onOpen: () -> Unit,
    onPauseResume: (() -> Unit)?,
    onStop: (() -> Unit)?
) {
    val layout = rememberLiveLayout(scale)
    val red = LiveActivityColors.RecordingRed
    Row(
        modifier = Modifier
            .fillMaxSize()
            .liveCardPadding(layout),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.width(layout.margin * 0.5f))
        RollingNumberText(
            text = timeText,
            color = if (isPaused) red.copy(alpha = 0.6f) else red,
            fontSize = layout.heroSize,
            lineHeight = layout.heroLineHeight,
            lineHeightStyle = layout.heroLineHeightStyle,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.clickable(onClick = onOpen)
        )
        Spacer(modifier = Modifier.width(layout.gap))
        LiveWaveform(
            color = red,
            active = !isPaused,
            modifier = Modifier
                .weight(1f)
                .height(layout.control * 0.62f)
                .clickable(onClick = onOpen)
        )
        Spacer(modifier = Modifier.width(layout.gap))
        if (onPauseResume != null) {
            LiveRoundButton(
                icon = if (isPaused) IslandIcons.Play else IslandIcons.Pause,
                contentDescription = if (isPaused) "Resume" else "Pause",
                morph = MorphShapes.PlayPause to !isPaused,
                accent = red,
                size = layout.control,
                style = LiveButtonStyle.TINTED,
                onClick = onPauseResume
            )
            Spacer(modifier = Modifier.width(layout.buttonGap))
        }
        if (onStop != null) {
            StopSquareButton(size = layout.control, color = red, onClick = onStop)
        }
    }
}

/** Timer / stopwatch / alarm card: big time with a small label, cancel (X) and pause / resume. */
@Composable
fun LiveTimerRow(
    timeText: String,
    label: String,
    accent: Color,
    isPaused: Boolean,
    scale: Float,
    onOpen: () -> Unit,
    onCancel: (() -> Unit)?,
    onPauseResume: (() -> Unit)?,
    countDown: Boolean = false
) {
    val layout = rememberLiveLayout(scale)
    Row(
        modifier = Modifier
            .fillMaxSize()
            .liveCardPadding(layout),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Cancel sits at the leading end, concentric with the card's corner; the time takes the middle
        if (onCancel != null) {
            LiveRoundButton(
                icon = IslandIcons.Close,
                contentDescription = "Cancel",
                accent = accent,
                size = layout.control,
                style = LiveButtonStyle.GLASS,
                iconScale = 0.42f,
                onClick = onCancel
            )
            Spacer(modifier = Modifier.width(layout.gap))
        } else {
            Spacer(modifier = Modifier.width(layout.margin * 0.5f))
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onOpen),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                color = accent.copy(alpha = 0.75f),
                fontSize = layout.labelSize,
                lineHeight = layout.labelLineHeight,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .alignByBaseline()
            )
            Spacer(modifier = Modifier.width(6.dp))
            RollingNumberText(
                text = timeText,
                color = if (isPaused && onPauseResume != null) accent.copy(alpha = 0.6f) else accent,
                fontSize = layout.heroSize,
                lineHeight = layout.heroLineHeight,
                lineHeightStyle = layout.heroLineHeightStyle,
                fontWeight = FontWeight.Medium,
                countDown = countDown,
                modifier = Modifier.alignByBaseline()
            )
        }
        if (onPauseResume != null) {
            Spacer(modifier = Modifier.width(layout.gap))
            LiveRoundButton(
                icon = if (isPaused) IslandIcons.Play else IslandIcons.Pause,
                contentDescription = if (isPaused) "Resume" else "Pause",
                morph = MorphShapes.PlayPause to !isPaused,
                accent = accent,
                size = layout.control,
                style = LiveButtonStyle.TINTED,
                onClick = onPauseResume
            )
        } else {
            Spacer(modifier = Modifier.width(layout.margin * 0.5f))
        }
    }
}

/**
 * The line under the app's name on [LiveAppTimerRow]: the notification's own words ("End of
 * session at 6:20 PM"), skipping a line that is only the time or only the app's name again.
 */
internal fun appTimerSubtitle(n: NotificationInfo, fallback: String): String =
    listOf(n.title, n.text).map { it.trim() }.firstOrNull { line ->
        line.isNotEmpty() && parseTimerTextMillis(line) == null &&
            !line.equals(n.appName.trim(), ignoreCase = true) && !line.equals("Paused", ignoreCase = true)
    } ?: fallback

/**
 * Timer / stopwatch card for an app other than the clock: the app's icon inside a ring of the
 * time left, the app's name over its own line, and the big time at the trailing end. A line too
 * long for the card fades out at its end instead of breaking off with "…".
 */
@Composable
fun LiveAppTimerRow(
    notification: NotificationInfo,
    timeText: String,
    accent: Color,
    isPaused: Boolean,
    scale: Float,
    onOpen: () -> Unit,
    onPauseResume: (() -> Unit)?,
    onCancel: (() -> Unit)?,
    fallbackLabel: String = "Timer"
) {
    val layout = rememberLiveLayout(scale)
    val appName = notification.appName.ifBlank { fallbackLabel }
    val subtitle = remember(notification.title, notification.text, notification.appName) {
        appTimerSubtitle(notification, fallbackLabel)
    }
    Row(
        modifier = Modifier
            .fillMaxSize()
            .liveCardPadding(layout),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconTimerRing(notification = notification, size = layout.control, color = accent)
            Spacer(modifier = Modifier.width(layout.gap))
            Column(modifier = Modifier.weight(1f)) {
                FadeEndText(
                    text = appName,
                    color = IslandTokens.TextPrimary,
                    fontSize = layout.titleSize,
                    lineHeight = layout.titleLineHeight,
                    fontWeight = FontWeight.SemiBold
                )
                FadeEndText(
                    text = subtitle,
                    color = IslandTokens.TextSecondary,
                    fontSize = layout.labelSize,
                    lineHeight = layout.labelLineHeight,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.width(layout.gap))
            RollingNumberText(
                text = timeText,
                color = if (isPaused && onPauseResume != null) accent.copy(alpha = 0.6f) else accent,
                fontSize = layout.heroSize,
                lineHeight = layout.heroLineHeight,
                lineHeightStyle = layout.heroLineHeightStyle,
                fontWeight = FontWeight.Medium,
                countDown = notification.liveTimerCountDown
            )
        }
        // One trailing control at most, so the name keeps its room: pause / resume, else cancel
        when {
            onPauseResume != null -> {
                Spacer(modifier = Modifier.width(layout.gap))
                LiveRoundButton(
                    icon = if (isPaused) IslandIcons.Play else IslandIcons.Pause,
                    contentDescription = if (isPaused) "Resume" else "Pause",
                    morph = MorphShapes.PlayPause to !isPaused,
                    accent = accent,
                    size = layout.control,
                    style = LiveButtonStyle.TINTED,
                    onClick = onPauseResume
                )
            }
            onCancel != null -> {
                Spacer(modifier = Modifier.width(layout.gap))
                LiveRoundButton(
                    icon = IslandIcons.Close,
                    contentDescription = "Cancel",
                    accent = accent,
                    size = layout.control,
                    style = LiveButtonStyle.GLASS,
                    iconScale = 0.42f,
                    onClick = onCancel
                )
            }
            else -> Spacer(modifier = Modifier.width(layout.margin * 0.5f))
        }
    }
}

/** How wide the fade at the end of a too-long line is. */
private val FADE_END_WIDTH = 28.dp

/**
 * One line of text that, when it doesn't fit, fades to nothing at its trailing end (the right,
 * or the left in a right-to-left language) instead of ending in "…". Short lines draw as usual.
 */
@Composable
private fun FadeEndText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier
) {
    var overflows by remember(text) { mutableStateOf(false) }
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { overflows = it.hasVisualOverflow },
        modifier = modifier
            .fillMaxWidth()
            .fadeEndWhen({ overflows }, FADE_END_WIDTH)
    )
}

/**
 * While [overflows] is true, the content fades to clear over the last [width] at its trailing
 * end (the right, or the left in a right-to-left language). Pair it with `TextOverflow.Clip`.
 */
@Composable
internal fun Modifier.fadeEndWhen(overflows: () -> Boolean, width: Dp): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return this
        .graphicsLayer {
            // The fade erases what's under it, so it needs a layer of its own
            compositingStrategy = if (overflows()) CompositingStrategy.Offscreen else CompositingStrategy.Auto
        }
        .drawWithContent {
            drawContent()
            if (!overflows()) return@drawWithContent
            val fade = width.toPx().coerceAtMost(size.width / 2f)
            val brush = if (rtl) {
                Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = fade)
            } else {
                Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - fade, endX = size.width)
            }
            drawRect(brush = brush, blendMode = BlendMode.DstIn)
        }
}

/**
 * The app's icon with the time ring around it: a countdown's ring drains as the time runs out,
 * a stopwatch's fills once a minute. Without an icon, the timer glyph sits inside instead.
 */
@Composable
fun AppIconTimerRing(notification: NotificationInfo, size: Dp, color: Color) {
    val fraction = rememberTimerRingFraction(notification)
    val icon = notification.iconBitmap
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            drawTimerRing(fraction.value, color, stroke = this.size.minDimension * 0.075f)
        }
        // The icon sits inside the ring with a hairline of black between them
        val inner = size * 0.70f
        if (icon != null) {
            Image(
                bitmap = remember(icon) { icon.asImageBitmap() },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(inner)
                    .clip(CircleShape)
            )
        } else {
            Icon(IslandIcons.Timer, contentDescription = null, tint = color, modifier = Modifier.size(inner * 0.72f))
        }
    }
}

/**
 * Expanded card for a live activity (recorder, timer, stopwatch, alarm, alert, ride / delivery /
 * flight, live score). Buttons fire the notification's own actions; the card stays until the app
 * ends the activity or the user swipes it away.
 */
@Composable
fun LiveActivityNotificationView(notification: NotificationInfo, kind: LiveActivityKind, onCollapse: () -> Unit, scale: Float) {
    val context = LocalContext.current
    val controls = remember(notification) { liveActivityControls(notification) }
    val timeText = liveActivityTimeText(notification)
    val isPaused = controls.isPaused || notification.liveTimerBaseMs <= 0L
    val open = {
        openTarget(context, notification.contentIntent, notification.packageName)
        onCollapse()
    }
    fun fire(action: NotificationAction?): (() -> Unit)? = action?.let { a ->
        {
            if (!sendIslandPendingIntent(context, a.actionIntent)) LiveActivityTester.onAction(notification, a)
            IslandStateManager.onNotificationActionPressed()
        }
    }
    when (kind) {
        LiveActivityKind.RECORDING -> LiveRecordingRow(
            timeText = timeText,
            isPaused = isPaused,
            scale = scale,
            onOpen = open,
            onPauseResume = fire(controls.pauseResume),
            onStop = fire(controls.stop)
        )
        LiveActivityKind.ALERT -> {
            val alert = remember(notification) { alertControls(notification) }
            LiveAlertView(
                notification = notification,
                scale = scale,
                onOpen = open,
                onStop = fire(alert.stop) ?: { IslandStateManager.dismissCurrentNotification(endingRingingOrAlert = true); Unit },
                onExtra = fire(alert.extra),
                extraLabel = alert.extra?.title
            )
        }
        LiveActivityKind.ALARM -> LiveTimerRow(
            timeText = if (notification.liveTimerBaseMs > 0L) timeText else alarmTimeShown(notification) ?: timeText,
            label = if ("snooz" in "${notification.title} ${notification.text}".lowercase()) "Snoozed" else "Alarm",
            accent = LiveActivityColors.AlarmYellow,
            isPaused = true,
            scale = scale,
            onOpen = open,
            onCancel = fire(controls.stop),
            onPauseResume = null,
            countDown = notification.liveTimerCountDown
        )
        LiveActivityKind.TRACKING -> LiveTrackingRow(notification, scale, onOpen = open)
        LiveActivityKind.SPORTS -> {
            val score = remember(notification) { parseLiveScore(notification) }
            if (score != null) LiveScoreRow(score, scale, onOpen = open) else LiveTrackingRow(notification, scale, onOpen = open)
        }
        // A countdown / stopwatch from any app but the clock (focus blockers, workouts, parking):
        // the card leads with whose it is, since "40:34" alone doesn't say
        else -> if (!isClockPackage(notification.packageName) && "clock" !in notification.appName.lowercase()) {
            LiveAppTimerRow(
                notification = notification,
                timeText = timeText,
                accent = LiveActivityColors.accentFor(kind),
                isPaused = isPaused,
                scale = scale,
                onOpen = open,
                onPauseResume = fire(controls.pauseResume),
                onCancel = fire(controls.stop),
                fallbackLabel = if (kind == LiveActivityKind.STOPWATCH) "Stopwatch" else "Timer"
            )
        } else LiveTimerRow(
            timeText = timeText,
            label = when {
                kind == LiveActivityKind.STOPWATCH -> "Stopwatch"
                "snooz" in "${notification.title} ${notification.text}".lowercase() -> "Snooze"
                else -> notification.title.takeIf { it.isNotBlank() && parseTimerTextMillis(it) == null && !it.equals("Paused", true) }
                    ?: "Timer"
            },
            accent = LiveActivityColors.accentFor(kind),
            isPaused = isPaused,
            scale = scale,
            onOpen = open,
            onCancel = fire(controls.stop),
            onPauseResume = fire(controls.pauseResume),
            countDown = notification.liveTimerCountDown
        )
    }
}

/** Height of the expanded card for each live-activity design. */
fun liveActivityCardHeight(kind: LiveActivityKind, scale: Float, fontScale: Float = 1f): Dp {
    val layout = LiveLayout(scale, fontScale)
    return if (kind == LiveActivityKind.ALERT) layout.alertCardHeight else layout.rowCardHeight
}

/** Corner radius of a live-activity card: concentric with its round end controls (see [LiveLayout]). */
fun liveActivityCornerRadius(scale: Float, fontScale: Float = 1f): Dp = LiveLayout(scale, fontScale).cornerRadius

/**
 * Ringing alarm or expired timer, shown on the full island: icon, "Time's up" / alarm name, the
 * overtime (or alarm time), then two wide pill buttons, +1:00 / Snooze and Stop.
 */
@Composable
fun LiveAlertView(
    notification: NotificationInfo,
    scale: Float,
    onOpen: () -> Unit,
    onStop: () -> Unit,
    onExtra: (() -> Unit)?,
    extraLabel: String?
) {
    val layout = rememberLiveLayout(scale)
    val isTimer = isTimerAlert(notification)
    val accent = LiveActivityColors.AlarmYellow
    val liveTime = rememberLiveTimerText(notification)
    // Time's up already shows the overtime with its minus; don't double it
    val trailing = liveTime?.let { if (it.startsWith("-")) it else "-$it" } ?: alarmTimeShown(notification)
    val headline = when {
        isTimer && notification.title.isNotBlank() && !notification.title.equals("Timer", ignoreCase = true) -> notification.title
        isTimer -> "Time's up"
        else -> notification.title.ifBlank { "Alarm" }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .liveCardPadding(layout)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(layout.control)
                .clickable(onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PulsingAlertIcon(
                icon = if (isTimer) IslandIcons.Timer else IslandIcons.Alarm,
                color = accent,
                size = layout.control
            )
            Spacer(modifier = Modifier.width(layout.gap))
            Column(modifier = Modifier.weight(1f)) {
                LiveEyebrow(if (isTimer) "Timer" else notification.appName.ifBlank { "Alarm" }, IslandTokens.TextSecondary, layout)
                Text(
                    text = headline,
                    color = IslandTokens.TextPrimary,
                    fontSize = layout.titleSize,
                    lineHeight = layout.titleLineHeight,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(layout.gap))
                RollingNumberText(
                    text = trailing,
                    color = accent,
                    fontSize = layout.heroSmallSize,
                    lineHeight = layout.heroSmallLineHeight,
                    lineHeightStyle = layout.heroLineHeightStyle,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(layout.margin * 0.5f))
            }
        }
        Spacer(modifier = Modifier.height(layout.gap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(layout.buttonGap)
        ) {
            if (onExtra != null) {
                AlertPillButton(
                    text = extraLabel?.takeIf { it.isNotBlank() } ?: if (isTimer) "+1:00" else "Snooze",
                    container = LiveActivityColors.Glass,
                    content = Color.White,
                    height = layout.control,
                    fontSize = layout.titleSize,
                    modifier = Modifier.weight(1f),
                    onClick = onExtra
                )
            }
            AlertPillButton(
                text = "Stop",
                container = accent,
                content = Color.Black,
                height = layout.control,
                fontSize = layout.titleSize,
                modifier = Modifier.weight(1f),
                onClick = onStop
            )
        }
    }
}

@Composable
private fun AlertPillButton(
    text: String,
    container: Color,
    content: Color,
    height: Dp,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(islandShape(height / 2))
            .background(container)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = content, fontSize = fontSize, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** I3.2: a ringing call's handset and answer button repeat their effect this often. */
private const val CALL_REPEAT_MS = 2_400L
internal val CALL_WIGGLE = IconEffect.Wiggle(repeatEveryMs = CALL_REPEAT_MS)

private val ALERT_ICON_BREATHE = IconEffect.Breathe(
    minAlpha = 1f,
    scaleFrom = 0.85f,
    scaleTo = 1f,
    periodMillis = MotionTween.ALERT_PULSE.millis * 2,
)

/** Alert icon in a tinted circle that gently pulses while ringing. */
@Composable
private fun PulsingAlertIcon(icon: ImageVector, color: Color, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(LiveActivityColors.tint(color)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            // I1.2: the engine's breathe, read in the layer only (was a per-frame recomposition).
            // Same character as before: 0.85 <-> 1 in size, 520 ms each way, no fading
            modifier = Modifier
                .size(size * 0.5f)
                .iconEffect(IconEffect.Wiggle(), trigger = IslandStateManager.iconSignals.collectAsState().value.alertStart)
                .iconEffect(ALERT_ICON_BREATHE)
        )
    }
}

/**
 * Ride / delivery / flight card: app icon, status title over details with a progress bar, and the
 * ETA (or the app's own status chip) as the hero in green.
 */
@Composable
fun LiveTrackingRow(notification: NotificationInfo, scale: Float, onOpen: () -> Unit) {
    val layout = rememberLiveLayout(scale)
    val accent = LiveActivityColors.TrackingGreen
    val chip = trackingChipText(notification)
    val hasBar = notification.maxProgress > 0 && notification.progress >= 0
    val motion = LocalIslandMotion.current
    val progress by animateFloatAsState(
        targetValue = notification.progressFraction,
        animationSpec = motion.spring(motion.trackingProgress),
        label = "tracking_progress"
    )
    Row(
        modifier = Modifier
            .fillMaxSize()
            .liveCardPadding(layout)
            .clickable(onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotificationAvatar(
            notification = notification,
            size = layout.control,
            showAppBadge = false,
            fallback = {
                Box(
                    Modifier.fillMaxSize().clip(CircleShape).background(LiveActivityColors.tint(accent)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(IslandIcons.Delivery, contentDescription = null, tint = accent, modifier = Modifier.size(layout.control * 0.44f))
                }
            }
        )
        Spacer(modifier = Modifier.width(layout.gap))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                text = notification.title,
                color = IslandTokens.TextPrimary,
                fontSize = layout.titleSize,
                lineHeight = layout.titleLineHeight,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
            )
            if (notification.text.isNotBlank()) {
                Text(
                    text = notification.text,
                    color = IslandTokens.TextSecondary,
                    fontSize = layout.captionSize,
                    lineHeight = layout.captionLineHeight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (hasBar) {
                Spacer(modifier = Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(LiveActivityColors.Glass)
                ) {
                    val journey = notification.journey
                    if (IslandFlags.journeyBar && journey != null) {
                        com.droidbubble.app.island.activity.JourneyBar(
                            journey, { progress }, accent, LiveActivityColors.Glass, Modifier.fillMaxWidth().height(4.dp),
                        )
                    } else Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
            }
        }
        if (chip != null) {
            Spacer(modifier = Modifier.width(layout.gap))
            RollingNumberText(
                text = chip,
                color = accent,
                fontSize = layout.heroSmallSize,
                lineHeight = layout.heroSmallLineHeight,
                lineHeightStyle = layout.heroLineHeightStyle,
                fontWeight = FontWeight.SemiBold,
                countDown = true
            )
            Spacer(modifier = Modifier.width(layout.margin * 0.5f))
        }
    }
}

/** Live score: team, big score, team, with the match clock / status under the score. */
@Composable
fun LiveScoreRow(score: LiveScore, scale: Float, onOpen: () -> Unit) {
    val layout = rememberLiveLayout(scale)
    Row(
        modifier = Modifier
            .fillMaxSize()
            .liveCardPadding(layout)
            .clickable(onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TeamBadge(score.home, layout)
        Spacer(modifier = Modifier.width(layout.gap))
        Text(
            text = score.home,
            color = IslandTokens.TextPrimary,
            fontSize = layout.titleSize,
            lineHeight = layout.titleLineHeight,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Column(
            modifier = Modifier.padding(horizontal = layout.gap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RollingNumberText(score.homeScore, LiveActivityColors.SportsWhite, layout.heroSmallSize, FontWeight.Bold, lineHeight = layout.heroSmallLineHeight, lineHeightStyle = layout.heroLineHeightStyle)
                Text(
                    text = " – ",
                    color = IslandTokens.TextTertiary,
                    fontSize = layout.heroSmallSize,
                    lineHeight = layout.heroSmallLineHeight,
                    fontWeight = FontWeight.Medium
                )
                RollingNumberText(score.awayScore, LiveActivityColors.SportsWhite, layout.heroSmallSize, FontWeight.Bold, lineHeight = layout.heroSmallLineHeight, lineHeightStyle = layout.heroLineHeightStyle)
            }
            if (!score.status.isNullOrBlank()) {
                Text(
                    text = score.status,
                    color = LiveActivityColors.TrackingGreen,
                    fontSize = layout.captionSize,
                    lineHeight = layout.captionLineHeight,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = score.away,
            color = IslandTokens.TextPrimary,
            fontSize = layout.titleSize,
            lineHeight = layout.titleLineHeight,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(layout.gap))
        TeamBadge(score.away, layout)
    }
}

/** Round badge with a team's initials, at the card's ends so it's concentric with the corners. */
@Composable
private fun TeamBadge(team: String, layout: LiveLayout) {
    val initials = remember(team) {
        team.split(' ', '-').filter { it.isNotBlank() }.let { words ->
            if (words.size >= 2) "${words[0].first()}${words[1].first()}" else team.take(3)
        }.uppercase()
    }
    Box(
        modifier = Modifier
            .size(layout.control)
            .clip(CircleShape)
            .background(LiveActivityColors.Glass),
        contentAlignment = Alignment.Center
    ) {
        Text(text = initials, color = Color.White, fontSize = layout.captionSize, lineHeight = layout.captionLineHeight, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/**
 * Countdown ring for the compact pill: a dim track with an arc for the time that's left, which
 * drains smoothly (one linear tween per second, no per-frame work in between).
 */
@Composable
fun TimerRingIcon(notification: NotificationInfo, size: Dp, color: Color) {
    val fraction = rememberTimerRingFraction(notification)
    Canvas(modifier = Modifier.size(size)) {
        drawTimerRing(fraction.value, color, stroke = this.size.minDimension * 0.16f)
    }
}

/**
 * How full a timer's ring is, 0..1. A countdown (or a paused timer) shows the share of its time
 * that is left; a running stopwatch sweeps once a minute. One linear tween per second.
 */
@Composable
fun rememberTimerRingFraction(notification: NotificationInfo): State<Float> {
    val base = notification.liveTimerBaseMs
    val countDown = notification.liveTimerCountDown || base <= 0L
    val pausedRemaining = remember(notification) {
        parseTimerTextMillis(notification.text) ?: parseTimerTextMillis(notification.title)
    }
    fun remainingNow(): Long = if (base > 0L) (base - IslandClock.wallMs()).coerceAtLeast(0L) else pausedRemaining ?: 0L
    fun minuteShare(elapsed: Long): Float = (elapsed.coerceAtLeast(0L) % 60_000L) / 60_000f
    val fraction = remember { Animatable(if (countDown) 1f else 0f) }
    val motion = LocalIslandMotion.current
    LaunchedEffect(notification.key, base, pausedRemaining, countDown) {
        if (!countDown) {
            // Stopwatch: base is when it started
            while (true) {
                val elapsed = IslandClock.wallMs() - base
                fraction.snapTo(minuteShare(elapsed))
                val next = minuteShare(elapsed + 1000L)
                if (next < fraction.value) {
                    // The minute rolls over: finish the lap, then start again from empty
                    fraction.animateTo(1f, motion.tween(MotionTween.COUNTDOWN_TICK))
                } else {
                    fraction.animateTo(next, motion.tween(MotionTween.COUNTDOWN_TICK))
                }
            }
        }
        val total = CountdownTotals.totalFor(notification.key, remainingNow())
        fraction.snapTo((remainingNow().toFloat() / total).coerceIn(0f, 1f))
        if (base <= 0L) return@LaunchedEffect
        while (fraction.value > 0f) {
            val next = ((remainingNow() - 1000L).coerceAtLeast(0L).toFloat() / total).coerceIn(0f, 1f)
            fraction.animateTo(next, motion.tween(MotionTween.COUNTDOWN_TICK))
        }
    }
    return fraction.asState()
}

/** A dim full track with the [fraction] arc over it, from 12 o'clock clockwise, inside the bounds. */
fun DrawScope.drawTimerRing(fraction: Float, color: Color, stroke: Float) {
    val inset = stroke / 2f
    val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
    drawCircle(color = color.copy(alpha = 0.25f), radius = size.minDimension / 2f - inset, style = Stroke(width = stroke))
    drawArc(
        color = color,
        startAngle = -90f,
        sweepAngle = 360f * fraction,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = stroke, cap = StrokeCap.Round)
    )
}

/** Leading icon of the compact pill for a live activity. */
@Composable
fun LiveActivityCompactIcon(
    kind: LiveActivityKind,
    notification: NotificationInfo,
    glyph: Dp = IslandTokens.Glyph.Compact,
    art: Dp = IslandTokens.Glyph.CompactArt,
) {
    val accent = LiveActivityColors.accentFor(kind)
    when (kind) {
        // I3.2: a ringing call's handset swings every 2.4 s until it is answered
        // An answered call: the green wave beside the green timer. It never opens the mic (Android
        // gives other apps silence during a call, and the mic dot would light up)
        LiveActivityKind.CALL -> if (!notification.isIncomingCall) LiveWaveform(
            color = accent,
            active = true,
            listen = false,
            bars = 7,
            modifier = Modifier.width(26.dp).height(16.dp)
        ) else DynamicIcon(
            IslandIcons.Compact.Call, contentDescription = null, tint = accent, size = glyph,
            effect = if (notification.isIncomingCall) CALL_WIGGLE else null,
            trigger = IslandStateManager.iconSignals.collectAsState().value.ringStart,
            active = notification.isIncomingCall,
        )
        LiveActivityKind.RECORDING -> LiveWaveform(
            color = accent,
            active = notification.liveTimerBaseMs > 0L,
            bars = 7,
            modifier = Modifier.width(26.dp).height(16.dp)
        )
        LiveActivityKind.TIMER -> if (notification.liveTimerCountDown || notification.liveTimerBaseMs <= 0L) {
            TimerRingIcon(notification = notification, size = glyph, color = accent)
        } else {
            TimerClockIcon(baseMs = notification.liveTimerBaseMs, countDown = false, size = glyph, color = accent)
        }
        LiveActivityKind.STOPWATCH -> if (notification.liveTimerBaseMs > 0L) {
            TimerClockIcon(baseMs = notification.liveTimerBaseMs, countDown = notification.liveTimerCountDown, size = glyph, color = accent)
        } else {
            Icon(IslandIcons.Compact.Timer, contentDescription = null, tint = accent, modifier = Modifier.size(glyph))
        }
        // I3.2: Time's up / a ringing alarm swings once as it starts, then breathes while it rings
        LiveActivityKind.ALERT -> Icon(
            if (isTimerAlert(notification)) IslandIcons.Compact.Timer else IslandIcons.Compact.Alarm,
            contentDescription = null,
            tint = accent,
            modifier = Modifier
                .size(glyph)
                .iconEffect(IconEffect.Wiggle(), trigger = IslandStateManager.iconSignals.collectAsState().value.alertStart)
                .iconEffect(ALERT_ICON_BREATHE)
        )
        LiveActivityKind.ALARM -> Icon(IslandIcons.Compact.Alarm, contentDescription = null, tint = accent, modifier = Modifier.size(glyph))
        LiveActivityKind.TRACKING -> NotificationAvatar(
            notification = notification,
            size = art,
            showAppBadge = false,
            fallback = { Icon(IslandIcons.Compact.Delivery, contentDescription = null, tint = accent, modifier = Modifier.size(glyph)) }
        )
        LiveActivityKind.SPORTS -> Icon(IslandIcons.Compact.Sports, contentDescription = null, tint = accent, modifier = Modifier.size(glyph))
        LiveActivityKind.NONE -> Icon(IslandIcons.Compact.Mic, contentDescription = null, tint = accent, modifier = Modifier.size(glyph).opticalCenter(IslandIcons.Compact.Mic))
    }
}

/**
 * Trailing text of the compact pill for the kinds that don't show a ticking time: ETA for rides,
 * the score, "Time's up", the alarm time. Null means "use the usual time / title".
 */
fun liveCompactText(n: NotificationInfo, kind: LiveActivityKind): String? = when (kind) {
    LiveActivityKind.TRACKING -> trackingChipText(n) ?: n.title
    LiveActivityKind.SPORTS -> parseLiveScore(n)?.let { "${it.homeScore}–${it.awayScore}" }
    LiveActivityKind.ALERT -> if (isTimerAlert(n)) "Time's up" else alarmTimeShown(n) ?: "Alarm"
    LiveActivityKind.ALARM -> if (n.liveTimerBaseMs > 0L) null else alarmTimeShown(n)
    else -> null
}
