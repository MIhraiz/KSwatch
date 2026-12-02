package io.github.mihraiz.kswatch

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class RecentColorsStateUiTest {

    @Test
    fun rememberShowsStoredColors() = runComposeUiTest {
        val store = FakeRecentColorsStore(listOf(Color.Red, Color.Green))
        var holder: RecentColorsState? = null
        setContent { holder = rememberRecentColorsState(store = store) }
        waitUntil(timeoutMillis = 3_000) { holder?.colors == listOf(Color.Red, Color.Green) }
    }

    @Test
    fun saveSurvivesLeavingComposition() = runComposeUiTest {
        val store = FakeRecentColorsStore(listOf(Color.Red)).apply { saveDelayMillis = 100 }
        var show by mutableStateOf(true)
        var holder: RecentColorsState? = null
        setContent { if (show) holder = rememberRecentColorsState(store = store) }
        waitForIdle()
        runOnUiThread { holder!!.add(Color.Blue) }
        show = false
        waitForIdle()
        waitUntil(timeoutMillis = 3_000) { store.stored == listOf(Color.Blue, Color.Red) }
    }
}
