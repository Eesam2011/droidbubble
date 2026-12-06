package com.droidbubble.app.sources

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A7.6 */
class DndGlanceTest {
    private val all = 1
    private val priority = 2
    private val none = 3
    private val alarms = 4

    @Test fun `first value at connect is silent`() {
        val r = DndRules()
        assertNull(r.onFilter(priority))
        assertEquals(DndLevel.Priority, r.current)
    }

    @Test fun `a change after the baseline gives one glance`() {
        val r = DndRules()
        r.onFilter(all)
        assertEquals(DndLevel.Priority, r.onFilter(priority))
        assertEquals(DndLevel.Off, r.onFilter(all))
    }

    @Test fun `unchanged value is silent`() {
        val r = DndRules()
        r.onFilter(all)
        assertNull(r.onFilter(all))
        r.onFilter(none)
        assertNull(r.onFilter(none))
    }

    @Test fun `each level maps`() {
        val r = DndRules()
        r.onFilter(all)
        assertEquals(DndLevel.Priority, r.onFilter(priority))
        assertEquals(DndLevel.TotalSilence, r.onFilter(none))
        assertEquals(DndLevel.Alarms, r.onFilter(alarms))
        assertEquals(DndLevel.Off, r.onFilter(all))
    }

    @Test fun `unknown is ignored and keeps state`() {
        val r = DndRules()
        r.onFilter(priority)
        assertNull(r.onFilter(0))
        assertEquals(DndLevel.Priority, r.current)
        assertNull(r.onFilter(priority)) // still unchanged
        assertEquals(DndLevel.Off, r.onFilter(all))
    }

    @Test fun `unknown as the first value does not become the baseline`() {
        val r = DndRules()
        assertNull(r.onFilter(0))
        assertNull(r.current)
        assertNull(r.onFilter(all)) // this is the baseline
        assertEquals(DndLevel.Priority, r.onFilter(priority))
    }

    @Test fun `out of range values are ignored`() {
        val r = DndRules()
        r.onFilter(all)
        assertNull(r.onFilter(-1))
        assertNull(r.onFilter(5))
        assertNull(r.onFilter(Int.MAX_VALUE))
        assertEquals(DndLevel.Off, r.current)
    }

    @Test fun `reset makes the next value a baseline again`() {
        val r = DndRules()
        r.onFilter(all)
        r.reset()
        assertNull(r.current)
        assertNull(r.onFilter(priority))
        assertEquals(DndLevel.Off, r.onFilter(all))
    }
}
