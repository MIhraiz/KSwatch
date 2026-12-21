package io.github.mihraiz.kswatch

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.currentComposer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.mihraiz.kswatch.helper.PickerTestTags
import java.lang.reflect.Method
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Calls the signatures of 1.0.0 the way code compiled against 1.0.0 does. Source cannot call them any
 * more, they are hidden. The recorded ABI files are the check that every one of them exists.
 */
@OptIn(ExperimentalTestApi::class)
class BinaryCompatibilityTest {

    private val seed = Color(0xff2e8b57)

    /** The 1.0.0 overload: the hidden one, so the shortest and synthetic. Matches name-mangled functions too. */
    private fun Class<*>.oldMethod(name: String): Method = methods
        .filter { it.name == name || it.name.startsWith("$name-") }
        .filter { !it.name.endsWith("\$default") }
        .also { assertEquals(2, it.size, "$name: $it") }
        .minBy { it.parameterCount }
        .also { assertTrue(it.isSynthetic, "$it is not hidden") }

    /** Calls a composable with every parameter left at its default, except the ones in [given]. */
    @Composable
    private fun Method.callWithDefaults(receiver: Any?, given: Map<Int, Any> = emptyMap()): Any? {
        val composerIndex = parameterTypes.indexOf(Composer::class.java)
        val arguments = parameterTypes.mapIndexed { index, type ->
            when {
                index == composerIndex -> currentComposer
                index == parameterCount - 1 -> given.keys.fold(-1) { mask, i -> mask and (1 shl i).inv() }
                index in given -> given.getValue(index)
                type == Int::class.java -> 0
                type == Long::class.java -> 0L
                type == Float::class.java -> 0f
                type == Boolean::class.java -> false
                else -> null
            }
        }
        return invoke(receiver, *arguments.toTypedArray())
    }

    @Test
    fun pickersOf100StillRun() {
        for (name in listOf("ClassicColorPicker", "CircleColorPicker", "RingColorPicker", "SimpleRingColorPicker")) {
            val method = Class.forName("io.github.mihraiz.kswatch.pickers.${name}Kt").oldMethod(name)
            runComposeUiTest {
                val state = ColorPickerState(seed)
                setContent { MaterialTheme { method.callWithDefaults(null, mapOf(1 to state)) } }
                waitForIdle()
                onNodeWithTag(PickerTestTags.Hex).assertHexDigits("ff2e8b57")
            }
        }
    }

    @Test
    fun styleFactoriesOf100StillReturnTheDefaults() = runComposeUiTest {
        val old = mutableListOf<Any?>()
        val new = mutableListOf<Any?>()
        setContent {
            MaterialTheme {
                for (name in listOf("classicStyle", "circleStyle", "ringStyle", "simpleRingStyle")) {
                    old += ColorPickerDefaults::class.java.oldMethod(name).callWithDefaults(ColorPickerDefaults)
                }
                new += ColorPickerDefaults.classicStyle()
                new += ColorPickerDefaults.circleStyle()
                new += ColorPickerDefaults.ringStyle()
                new += ColorPickerDefaults.simpleRingStyle()
            }
        }
        waitForIdle()
        assertEquals(new.toList(), old.toList())
    }

    @Test
    fun labelsOf100KeepTheNewTexts() {
        val describe: (Color) -> String = { "named" }
        val increase: (String) -> String = { "+$it" }
        val decrease: (String) -> String = { "-$it" }
        val factory = ColorPickerDefaults::class.java.oldMethod("labels")
        val labels = factory.invoke(ColorPickerDefaults, "C", "H", "S", "B", "A", "P", increase, decrease, describe)
        val expected = ColorPickerDefaults.labels("C", "H", "S", "B", "A", "P", increase, decrease) { "named" }
            .copy(describeColor = describe)
        assertEquals(expected, labels)

        val custom = ColorPickerDefaults.labels(hexField = "F", hexPlaceholder = "P2", hexError = "E")
        val copy = ColorPickerLabels::class.java.oldMethod("copy")
            .invoke(custom, "C", "H", "S", "B", "A", "P", increase, decrease, describe) as ColorPickerLabels
        assertEquals("C", copy.colorArea)
        assertEquals("F", copy.hexField)
        assertEquals("P2", copy.hexPlaceholder)
        assertEquals("E", copy.hexError)
    }

    @Test
    fun styleCopiesOf100KeepTheHexFieldStyle() = runComposeUiTest {
        var styles = emptyList<ColorPickerStyle>()
        setContent {
            MaterialTheme {
                val hexField = ColorPickerDefaults.hexFieldStyle(shape = RectangleShape)
                styles = listOf(
                    ColorPickerDefaults.classicStyle(hexField = hexField),
                    ColorPickerDefaults.circleStyle(hexField = hexField),
                    ColorPickerDefaults.ringStyle(hexField = hexField),
                    ColorPickerDefaults.simpleRingStyle(hexField = hexField),
                )
            }
        }
        waitForIdle()
        for (style in styles) {
            // The synthetic `copy$default` of 1.0.0 with every argument left out.
            val old = style.javaClass.methods
                .filter { it.name.startsWith("copy") && it.name.endsWith("\$default") }
                .minBy { it.parameterCount }
            val arguments = old.parameterTypes.mapIndexed { index, type ->
                when {
                    index == 0 -> style
                    index == old.parameterCount - 2 -> -1
                    type == Long::class.java -> 0L
                    type == Float::class.java -> 0f
                    else -> null
                }
            }
            assertEquals(style, assertNotNull(old.invoke(null, *arguments.toTypedArray())))
        }
    }
}
