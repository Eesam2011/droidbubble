package com.droidbubble.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.droidbubble.app.theme.DroidbubbleTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** C5.2: the per-app filter reads the settings, so its switches stay right. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class AppFilterSheetTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val apps = listOf(
        AppItem(packageName = "com.a", appName = "Alpha", icon = null, isBlocked = false),
        AppItem(packageName = "com.b", appName = "Beta", icon = null, isBlocked = false),
    )

    @Test
    fun switchesFollowTheBlockedSet() {
        val blocked = mutableStateOf(setOf("com.b"))
        val toggled = mutableListOf<String>()
        rule.setContent {
            DroidbubbleTheme {
                AppFilterSheetContent(
                    apps = apps, blocked = blocked.value, isLoading = false, query = "",
                    onQueryChange = {}, onToggle = { toggled += it },
                )
            }
        }
        rule.onNodeWithText("Apps on the island").assertExists()
        rule.onNodeWithContentDescription("Show Alpha on the island").assertIsOn()
        // Beta's AppItem snapshot says shown, but the settings say hidden: the settings win
        rule.onNodeWithContentDescription("Show Beta on the island").assertIsOff()

        rule.onNodeWithContentDescription("Show Alpha on the island").performClick()
        assertEquals(listOf("com.a"), toggled)

        // A change made elsewhere (sheet closed and reopened) shows at once
        rule.runOnIdle { blocked.value = emptySet() }
        rule.onNodeWithContentDescription("Show Beta on the island").assertIsOn()
    }

    @Test
    fun summaryAndOrder() {
        assertEquals("All apps", appFilterSummary(emptySet()))
        assertEquals("1 app hidden", appFilterSummary(setOf("a")))
        assertEquals("3 apps hidden", appFilterSummary(setOf("a", "b", "c")))
        assertEquals(listOf("com.b", "com.a"), appFilterOrder(apps, setOf("com.b"), "").map { it.packageName })
        assertEquals(listOf("com.a"), appFilterOrder(apps, emptySet(), "alp").map { it.packageName })
    }
}
