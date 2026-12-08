package com.droidbubble.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.theme.DroidbubbleTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** C5.6: accessibility for the activity reorder list. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class ActivityPriorityListTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val keys = listOf("CALL", "MEDIA", "NOTIFICATION", "PROGRESS", "RECORDING")
    private val moves = mutableListOf<Pair<Int, Int>>()

    private fun show() {
        rule.setContent {
            DroidbubbleTheme {
                ActivityPriorityList(
                    keys = keys,
                    checked = { true },
                    onMove = { from, to -> moves += from to to },
                    onToggle = { _, _ -> },
                    hapticsEnabled = false
                )
            }
        }
    }

    private fun actions(key: String) = rule.onNodeWithTag("activity_row_$key")
        .fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions).orEmpty()

    @Test
    fun moveDownOnFirstRow_callsOnMove() {
        show()
        val down = actions("CALL").first { it.label == "Move down" }
        rule.runOnUiThread { assertTrue(down.action()) }
        assertEquals(listOf(0 to 1), moves)
    }

    @Test
    fun moveToTopOnLastRow_callsOnMove() {
        show()
        val top = actions("RECORDING").first { it.label == "Move to top" }
        rule.runOnUiThread { top.action() }
        assertEquals(listOf(4 to 0), moves)
    }

    @Test
    fun firstRowHasNoMoveUpOrTop_lastRowHasNoMoveDown() {
        show()
        assertEquals(listOf("Move down"), actions("CALL").map { it.label })
        assertEquals(listOf("Move up", "Move to top"), actions("RECORDING").map { it.label })
        assertEquals(listOf("Move up", "Move to top", "Move down"), actions("NOTIFICATION").map { it.label })
    }

    @Test
    fun stateDescriptionReportsPosition() {
        show()
        fun desc(key: String) = rule.onNodeWithTag("activity_row_$key")
            .fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        assertEquals("Position 1 of 5", desc("CALL"))
        assertEquals("Position 5 of 5", desc("RECORDING"))
    }

    @Test
    fun handleTouchTargetIsAtLeast48dp() {
        show()
        val b = rule.onNodeWithTag("activity_handle_CALL", useUnmergedTree = true).getBoundsInRoot()
        // DpRect: right - left / bottom - top
        assertTrue("width ${b.right - b.left}", b.right - b.left >= 48.dp)
        assertTrue("height ${b.bottom - b.top}", b.bottom - b.top >= 48.dp)
    }

    @Test
    fun movedTo_movesAndIgnoresBadIndices() {
        assertEquals(listOf("B", "A", "C"), movedTo(listOf("A", "B", "C"), 0, 1))
        assertEquals(listOf("C", "A", "B"), movedTo(listOf("A", "B", "C"), 2, 0))
        val same = listOf("A", "B")
        assertEquals(same, movedTo(same, 1, 1))
        assertEquals(same, movedTo(same, 0, 5))
        assertEquals(same, movedTo(same, -1, 0))
    }
}
