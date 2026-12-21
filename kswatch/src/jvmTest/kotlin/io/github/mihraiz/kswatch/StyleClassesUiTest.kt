package io.github.mihraiz.kswatch

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.mihraiz.kswatch.helper.LocalRecompositionProbe
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class StyleClassesUiTest {

    /** Fails if the style's `equals` falls back to identity: a fresh equal style would recompose the picker. */
    @Test
    fun parentRecompositionSkipsStyledPicker() = runComposeUiTest {
        val counts = mutableMapOf<String, Int>()
        val state = ColorPickerState(androidx.compose.ui.graphics.Color(0xff2e8b57))
        var tick by mutableStateOf(0)
        setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalRecompositionProbe provides { counts[it] = (counts[it] ?: 0) + 1 }) {
                    tick // the parent scope reads the tick, so it recomposes with every change
                    ClassicColorPicker(state = state, style = ColorPickerDefaults.classicStyle(), showPreview = false)
                }
            }
        }
        waitForIdle()
        assertTrue((counts["picker"] ?: 0) >= 1, "the probe is wired: $counts")
        counts.clear()
        tick++
        waitForIdle()
        assertEquals(null, counts["picker"], "the picker recomposed for an equal style: $counts")
    }

    /**
     * E5 option B: no `componentN` on any style class. (The constructor is Kotlin-`internal`, which the JVM
     * shows as public; the ABI dump is the check for it.)
     */
    @Test
    fun styleClassesHaveNoComponentFunctions() {
        val classes = listOf(
            SlideBarStyle::class, SwatchRowStyle::class, HexFieldStyle::class, ClassicColorPickerStyle::class,
            CircleColorPickerStyle::class, RingColorPickerStyle::class, SimpleRingColorPickerStyle::class,
        )
        for (kClass in classes) {
            val java = kClass.java
            assertFalse(
                java.methods.any { it.name.matches(Regex("component\\d+")) },
                "${java.simpleName}: componentN",
            )
        }
    }
}
