package com.droidbubble.app.island

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** C2.1: the settings pages' preview sample. */
@OptIn(ExperimentalCoroutinesApi::class)
class PreviewSampleTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher(TestCoroutineScheduler()))
        IslandStateManager.resetForTest()
    }

    @After
    fun tearDown() {
        LiveActivityTester.clear()
        IslandStateManager.resetForTest()
        Dispatchers.resetMain()
    }

    @Test
    fun showAndClear() {
        LiveActivityTester.showPreview()
        assertEquals(LiveActivityTester.PREVIEW_KEY, IslandStateManager.activeProgress.value?.key)
        assertTrue(LiveActivityTester.isTest(LiveActivityTester.PREVIEW_KEY))
        LiveActivityTester.clearPreview()
        assertNull(IslandStateManager.activeProgress.value)
    }

    @Test
    fun clearAlsoRemovesThePreview() {
        LiveActivityTester.showPreview()
        LiveActivityTester.clear()
        assertNull(IslandStateManager.activeProgress.value)
    }

    @Test
    fun theSampleIsNoLiveActivityKind() {
        assertEquals(LiveActivityKind.NONE, liveActivityKind(LiveActivityTester.previewNotification()))
    }

    @Test
    fun clearingThePreviewLeavesARealDownload() {
        val real = com.droidbubble.app.model.NotificationInfo(
            key = "real", packageName = "com.android.vending", appName = "Play", title = "Downloading", text = "",
            progress = 10, maxProgress = 100,
        )
        IslandStateManager.updateProgress(real)
        LiveActivityTester.showPreview()
        LiveActivityTester.clearPreview()
        assertEquals("real", IslandStateManager.activeProgress.value?.key)
    }
}
