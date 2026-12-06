package com.droidbubble.app.island.activity

import com.droidbubble.app.island.activity.controls.ControlRole
import com.droidbubble.app.island.alertControls
import com.droidbubble.app.island.liveActivityControls
import com.droidbubble.app.model.NotificationAction
import com.droidbubble.app.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A4.3: controls are picked by role in any covered language; English picks the same buttons as before. */
class ControlsMappingTest {

    private fun n(title: String, text: String, vararg actions: String, roles: List<ControlRole?> = emptyList()) = NotificationInfo(
        key = "k", packageName = "p", appName = "A", title = title, text = text, isOngoing = true,
        actions = actions.mapIndexed { i, t -> NotificationAction(t, null, role = roles.getOrNull(i) ?: ControlRole.UNKNOWN) },
    )

    @Test
    fun english_unchanged() {
        val c = liveActivityControls(n("Timer", "", "Pause", "+1:00", "Cancel"))
        assertEquals("Pause", c.pauseResume?.title)
        assertEquals("Cancel", c.stop?.title)
        val s = liveActivityControls(n("Stopwatch", "", "Pause", "Lap"))
        assertNull(s.stop)
        val a = alertControls(n("Wake up", "7:00 AM", "Snooze", "Dismiss"))
        assertEquals("Snooze", a.extra?.title)
        assertEquals("Dismiss", a.stop?.title)
    }

    @Test
    fun arabicTimer_andRussianRecorder() {
        val ar = liveActivityControls(n("المؤقت", "", "إيقاف مؤقت", "إلغاء"))
        assertEquals("إيقاف مؤقت", ar.pauseResume?.title)
        assertEquals("إلغاء", ar.stop?.title)
        val ru = liveActivityControls(n("00:12", "Запись", "Пауза", "Стоп"))
        assertEquals("Пауза", ru.pauseResume?.title)
        assertEquals("Стоп", ru.stop?.title)
    }

    @Test
    fun pausedInGerman_andByRole() {
        assertTrue(liveActivityControls(n("Timer", "Pausiert", "Fortsetzen")).isPaused)
        assertTrue(liveActivityControls(n("Timer", "", "Weiter", roles = listOf(ControlRole.RESUME))).isPaused)
    }

    @Test
    fun spanishAlarm() {
        val a = alertControls(n("Alarma", "7:00", "Posponer", "Descartar"))
        assertEquals("Posponer", a.extra?.title)
        assertEquals("Descartar", a.stop?.title)
    }
}
