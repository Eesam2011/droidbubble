package com.droidbubble.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.theme.DroidbubbleTheme
import com.droidbubble.app.util.AppReleaseInfo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** C5.3: the quiet update row in each state. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class UpdateRowTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val release = AppReleaseInfo("v2.1", "2.1", "2.1", "", isBeta = true, downloadUrl = "", apkSize = 0L)
    private var checks = 0
    private var opens = 0

    private fun show(state: MainScreenViewModel.UpdateState) {
        rule.setContent {
            DroidbubbleTheme { UpdateRow(state, "2.0", onCheck = { checks++ }, onOpen = { opens++ }) }
        }
    }

    @Test
    fun texts() {
        assertEquals("Version 2.0 · Tap to check", updateRowText(MainScreenViewModel.UpdateState.Idle, "2.0"))
        assertEquals("Checking…", updateRowText(MainScreenViewModel.UpdateState.Checking, "2.0"))
        assertEquals("Version 2.0 · Up to date", updateRowText(MainScreenViewModel.UpdateState.UpToDate, "2.0"))
        assertEquals("Update available · 2.1", updateRowText(MainScreenViewModel.UpdateState.Available(release), "2.0"))
        assertEquals("Downloading · 42%", updateRowText(MainScreenViewModel.UpdateState.Downloading(release, 0.42f), "2.0"))
    }

    @Test
    fun idle_tapChecks() {
        show(MainScreenViewModel.UpdateState.Idle)
        rule.onNodeWithText("App updates").assertExists()
        rule.onNodeWithTag(UpdateRowTestTags.ROW).performClick()
        assertEquals(1, checks)
        assertEquals(0, opens)
    }

    @Test
    fun available_showsBetaAndOpensTheSheet() {
        show(MainScreenViewModel.UpdateState.Available(release))
        rule.onNodeWithText("BETA").assertExists()
        rule.onNodeWithTag(UpdateRowTestTags.ROW).performClick()
        assertEquals(1, opens)
        assertEquals(0, checks)
    }

    @Test
    fun upToDate() {
        show(MainScreenViewModel.UpdateState.UpToDate)
        rule.onNodeWithText("Version 2.0 · Up to date").assertExists()
    }
}
