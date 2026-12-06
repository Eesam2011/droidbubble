package com.droidbubble.app.island.activity

import com.droidbubble.app.island.activity.adapters.CallExtras
import com.droidbubble.app.island.activity.adapters.CallState
import com.droidbubble.app.island.activity.adapters.ResolvedAction
import com.droidbubble.app.island.activity.controls.ActionSnapshot
import com.droidbubble.app.island.activity.controls.ControlRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A3.2: call state, extra controls and the duration base, all pure. */
class CallExtrasTest {

    private fun act(title: String, role: ControlRole) = ResolvedAction(ActionSnapshot(title), role)

    private fun read(
        callType: Int = 0, video: Boolean = false, verification: String? = null,
        answer: Boolean = false, decline: Boolean = false, hangUp: Boolean = false,
        category: String? = "call", actions: List<ResolvedAction> = emptyList(),
    ) = CallExtras.read(callType, video, verification, answer, decline, hangUp, category, actions)

    @Test
    fun callTypeMapsToState() {
        assertEquals(CallState.RINGING, read(callType = 1).state)
        assertEquals(CallState.ONGOING, read(callType = 2).state)
        assertEquals(CallState.SCREENING, read(callType = 3).state)
    }

    @Test
    fun unknownCallTypeIsGuessedFromButtonsInTheCallCategoryOnly() {
        assertEquals(CallState.RINGING, read(answer = true, decline = true).state)
        assertEquals(CallState.ONGOING, read(hangUp = true).state)
        assertEquals(CallState.UNKNOWN, read(answer = true, decline = true, hangUp = true).state)
        assertEquals(CallState.UNKNOWN, read(answer = true, decline = true, category = "msg").state)
        assertEquals(CallState.UNKNOWN, read(callType = 9).state)
        assertEquals(CallState.UNKNOWN, read(category = null, hangUp = true).state)
    }

    @Test
    fun videoAndVerificationPassThrough() {
        val r = read(callType = 1, video = true, verification = "  Verified caller  ")
        assertTrue(r.isVideo)
        assertEquals("Verified caller", r.verificationText)
        assertNull(read(verification = "   ").verificationText)
        assertNull(read(verification = null).verificationText)
        assertFalse(read().isVideo)
    }

    @Test
    fun muteThenSpeaker_andNeverAnswerDeclineOrHangUp() {
        val actions = listOf(
            act("a", ControlRole.ANSWER), act("s", ControlRole.SPEAKER), act("d", ControlRole.DECLINE),
            act("m", ControlRole.MUTE), act("h", ControlRole.HANG_UP), act("x", ControlRole.UNKNOWN),
        )
        val r = read(callType = 2, actions = actions)
        assertEquals(listOf(ControlRole.MUTE, ControlRole.SPEAKER), r.extraControls.map { it.role })
    }

    @Test
    fun unmuteCountsAsTheMuteSlot_andOnlyOnePerGroup() {
        val actions = listOf(
            act("1", ControlRole.UNMUTE), act("2", ControlRole.MUTE),
            act("3", ControlRole.SPEAKER), act("4", ControlRole.SPEAKER),
        )
        val r = CallExtras.extraControls(actions)
        assertEquals(2, r.size)
        assertEquals(listOf("1", "3"), r.map { it.action.title })
    }

    @Test
    fun speakerAloneIsKept_andNothingElseGivesNone() {
        assertEquals(listOf(ControlRole.SPEAKER), CallExtras.extraControls(listOf(act("s", ControlRole.SPEAKER))).map { it.role })
        assertTrue(CallExtras.extraControls(listOf(act("a", ControlRole.ANSWER), act("o", ControlRole.OPEN))).isEmpty())
        assertTrue(CallExtras.extraControls(emptyList()).isEmpty())
    }

    @Test
    fun ringingGetsNoExtraControls_butOngoingAndScreeningDo() {
        val actions = listOf(act("m", ControlRole.MUTE))
        assertTrue(read(callType = 1, actions = actions).extraControls.isEmpty())
        assertEquals(1, read(callType = 2, actions = actions).extraControls.size)
        assertEquals(1, read(callType = 3, actions = actions).extraControls.size)
    }

    @Test
    fun durationBase_usesWhenWithChronometer_elseTheTransition() {
        assertEquals(1_000L, CallExtras.durationBase(true, 1_000L, 5_000L))
        assertEquals(5_000L, CallExtras.durationBase(false, 1_000L, 5_000L))
        assertEquals(5_000L, CallExtras.durationBase(true, 0L, 5_000L))
        assertNull(CallExtras.durationBase(false, 1_000L, null))
        assertEquals(1_000L, CallExtras.durationBase(true, 1_000L, null))
    }

    @Test
    fun answeredIsRingingOrScreeningToOngoing() {
        assertTrue(CallExtras.isAnswered(CallState.RINGING, CallState.ONGOING))
        assertTrue(CallExtras.isAnswered(CallState.SCREENING, CallState.ONGOING))
        assertFalse(CallExtras.isAnswered(CallState.ONGOING, CallState.ONGOING))
        assertFalse(CallExtras.isAnswered(null, CallState.ONGOING))
        assertFalse(CallExtras.isAnswered(CallState.RINGING, CallState.RINGING))
    }
}
