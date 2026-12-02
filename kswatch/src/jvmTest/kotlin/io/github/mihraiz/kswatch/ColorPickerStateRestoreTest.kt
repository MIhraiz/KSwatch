package io.github.mihraiz.kswatch

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame

@OptIn(ExperimentalTestApi::class)
class ColorPickerStateRestoreTest {

    @Test
    fun stateSurvivesSaveAndRestore() = runComposeUiTest {
        var show by mutableStateOf(true)
        var registry = SaveableStateRegistry(null) { true }
        var seen: ColorPickerState? = null
        setContent {
            if (show) CompositionLocalProvider(LocalSaveableStateRegistry provides registry) {
                seen = rememberColorPickerState(Color.Red)
            }
        }
        waitForIdle()
        val original = seen!!
        original.color = Color(0x802e8b57)
        waitForIdle()
        val saved = runOnUiThread { registry.performSave() }
        show = false; waitForIdle()
        registry = SaveableStateRegistry(saved) { true }
        show = true; waitForIdle()
        assertNotSame(original, seen)
        assertEquals(Color(0x802e8b57).value, seen!!.color.value)
    }
}
