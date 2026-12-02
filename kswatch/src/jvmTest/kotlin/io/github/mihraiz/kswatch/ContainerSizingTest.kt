package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.compose.ui.window.DialogProperties
import io.github.mihraiz.kswatch.helper.LocalRecompositionProbe
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ContainerSizingTest {

    private val counts = mutableMapOf<String, Int>()

    private fun ComposeUiTest.widthOf(tag: String): Dp = onNodeWithTag(tag).getUnclippedBoundsInRoot().width

    /** [ContainerContent] in a host box of [w] x [h], content tagged "content". */
    private fun ComposeUiTest.hosted(w: Dp, h: Dp, content: @Composable () -> Unit) {
        setContent {
            MaterialTheme {
                Box(Modifier.size(w, h)) {
                    ContainerContent(PaddingValues(24.dp), Modifier.testTag("content")) { content() }
                }
            }
        }
        waitForIdle()
    }

    private fun canvasIn(w: Dp, h: Dp, expected: Dp) = runComposeUiTest {
        hosted(w, h) { ClassicColorPicker() }
        assertEquals(expected, widthOf(PickerTestTags.Canvas), "$w x $h canvas")
    }

    /** C1 */
    @Test
    fun phoneWidthReachesTheCap() = canvasIn(411.dp, 900.dp, 360.dp)

    /** C2 */
    @Test
    fun narrowWindowLeavesThePadding() = canvasIn(320.dp, 700.dp, 272.dp)

    /** C3 */
    @Test
    fun wideWindowStopsAtTheCap() = runComposeUiTest {
        hosted(1000.dp, 800.dp) { ClassicColorPicker() }
        assertEquals(360.dp, widthOf(PickerTestTags.Canvas), "canvas")
        assertEquals(408.dp, widthOf("content"), "content area with padding")
    }

    /** C4: half the height bounds the width, down to the 160 dp floor. */
    @Test
    fun shortWindowIsBoundedByHalfTheHeight() {
        canvasIn(900.dp, 400.dp, 200.dp)
        canvasIn(600.dp, 200.dp, 160.dp)
    }

    /** C5 */
    @Test
    fun hostCanKeepAFixedWidth() = runComposeUiTest {
        hosted(411.dp, 900.dp) { ClassicColorPicker(modifier = Modifier.requiredWidth(240.dp)) }
        val canvas = onNodeWithTag(PickerTestTags.Canvas).getUnclippedBoundsInRoot()
        val content = onNodeWithTag("content").getUnclippedBoundsInRoot()
        assertEquals(240.dp, canvas.width, "canvas")
        assertEquals(408.dp, content.width, "content area with padding")
        val canvasCentre = (canvas.left + canvas.right) / 2
        val contentCentre = (content.left + content.right) / 2
        assertTrue(
            (canvasCentre - contentCentre).value.let { it > -0.5f && it < 0.5f },
            "canvas centre $canvasCentre, content centre $contentCentre",
        )
    }

    /** C6 */
    @Test
    fun otherContentIsStretched() = runComposeUiTest {
        hosted(411.dp, 900.dp) { Box(Modifier.height(10.dp).testTag("x")) }
        assertEquals(360.dp, widthOf("x"))
    }

    /**
     * C7: the real containers in a phone-sized and a desktop-sized window, picker without a modifier.
     * The dialog does not use the platform default width (the desktop one allows 320 dp below a 480 dp
     * window); it keeps a 24 dp margin to the window edges instead.
     */
    @Test
    fun realContainersUseTheWidth() {
        val containers: Map<String, @Composable (@Composable () -> Unit) -> Unit> = mapOf(
            "dialog" to { content -> ColorPickerDialog(show = true, onDismissRequest = {}, content = content) },
            "sheet" to { content -> ColorPickerBottomSheet(show = true, onDismissRequest = {}, content = content) },
            "platformDialog" to { content ->
                ColorPickerDialog(show = true, onDismissRequest = {}, properties = DialogProperties(), content = content)
            },
        )
        for ((name, container) in containers) {
            for ((w, h) in listOf(411 to 900, 1200 to 900)) runDesktopComposeUiTest(w, h) {
                setContent { MaterialTheme { container { ClassicColorPicker() } } }
                waitForIdle()
                val canvas = widthOf(PickerTestTags.Canvas)
                when {
                    w > 411 -> assertEquals(360.dp, canvas, "$name in $w x $h")
                    // 411 - 2 x 24 dp margin - 2 x 24 dp padding.
                    name == "dialog" -> assertEquals(315.dp, canvas, "$name in $w x $h")
                    // A host that keeps the platform width gets no extra margin: 320 - 2 x 24 dp padding.
                    name == "platformDialog" -> assertEquals(272.dp, canvas, "$name in $w x $h")
                    else -> assertTrue(canvas > 300.dp, "$name in $w x $h: canvas $canvas")
                }
            }
        }
    }

    /** C8: a container resize rebuilds the draw caches without recomposing the picker. */
    @Test
    fun containerResizeDoesNotRecomposeThePicker() = runComposeUiTest {
        var w by mutableStateOf(411.dp)
        setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalRecompositionProbe provides { counts[it] = (counts[it] ?: 0) + 1 }) {
                    Box(Modifier.size(w, 900.dp)) {
                        ContainerContent(PaddingValues(24.dp)) { ClassicColorPicker(showPreview = false) }
                    }
                }
            }
        }
        waitForIdle()
        assertTrue((counts["picker"] ?: 0) >= 1, "the probe is wired")
        val before = widthOf(PickerTestTags.Canvas)
        counts.clear()
        w = 320.dp
        waitForIdle()
        assertTrue(before != widthOf(PickerTestTags.Canvas), "the canvas did not resize: $before")
        assertTrue((counts["cache:canvas"] ?: 0) >= 1, "ran: $counts")
        assertEquals(null, counts["picker"], "ran: $counts")
    }
}
