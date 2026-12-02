package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.pickers.CircleColorPicker
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import io.github.mihraiz.kswatch.pickers.RingColorPicker
import io.github.mihraiz.kswatch.pickers.SimpleRingColorPicker
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/**
 * Generator for the README images, not a test of behaviour. It returns at once unless the
 * environment variable `KSWATCH_SCREENSHOTS_DIR` names a directory; then it renders the
 * pickers off-screen with fixed content and writes the PNG files there.
 *
 * Run (PowerShell): set `KSWATCH_SCREENSHOTS_DIR` to the absolute `assets` path, then
 * `.\gradlew.bat :kswatch:jvmTest --tests "*ReadmeScreenshots*" --rerun`, then unset it.
 */
@OptIn(ExperimentalTestApi::class)
class ReadmeScreenshots {

    private val seed = Color(0xff2e8b57)
    private val palette = listOf(
        Color(0xfff44336), Color(0xffff9800), Color(0xffffeb3b), Color(0xff4caf50),
        Color(0xff00bcd4), Color(0xff2196f3), Color(0xff9c27b0), Color(0xff795548),
    )
    private val recents = listOf(Color(0xffe91e63), Color(0xff3f51b5), Color(0xff009688))

    @Test
    fun generate() {
        val dir = System.getenv("KSWATCH_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() }?.let(::File) ?: return
        dir.mkdirs()
        // 1000 dp: room for every picker at its preferred size (SimpleRing 280 dp).
        render(File(dir, "colorPickers.png"), 2000, 1400, lightColorScheme()) { fourPickers() }
        render(File(dir, "colorPickersDark.png"), 2000, 1400, darkColorScheme()) { fourPickers() }
        containers(File(dir, "containers.png"))
        render(File(dir, "circleColorPicker.png"), 960, 760, lightColorScheme()) { circlePickers() }
    }

    @Composable
    private fun fourPickers() {
        val recentsState = rememberRecentColorsState(store = FakeRecentColorsStore(recents))
        Row(
            Modifier.padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.Top,
        ) {
            ClassicColorPicker(
                state = ColorPickerState(seed), palette = palette, recentColorsState = recentsState, onConfirm = {},
            )
            CircleColorPicker(
                state = ColorPickerState(seed), palette = palette, recentColorsState = recentsState, onConfirm = {},
            )
            RingColorPicker(
                state = ColorPickerState(seed), palette = palette, recentColorsState = recentsState, onConfirm = {},
            )
            SimpleRingColorPicker(
                state = ColorPickerState(seed), palette = palette, recentColorsState = recentsState, onConfirm = {},
            )
        }
    }

    @Composable
    private fun circlePickers() {
        Row(Modifier.padding(24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            CircleColorPicker(state = ColorPickerState(seed), lightCenter = true)
            CircleColorPicker(state = ColorPickerState(seed), lightCenter = false)
        }
    }

    // 500 x 650 dp: wide enough for the 360 dp content plus padding and the dialog margin.
    private fun containers(file: File) = runDesktopComposeUiTest(1000, 1300) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(2f)) {
                MaterialTheme(colorScheme = lightColorScheme()) {
                    ColorPickerDialog(show = true, onDismissRequest = {}) {
                        ClassicColorPicker(state = ColorPickerState(seed), onConfirm = {})
                    }
                }
            }
        }
        waitForIdle()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        write(onNode(isDialog()), file)
    }

    private fun render(
        file: File,
        width: Int,
        height: Int,
        scheme: ColorScheme,
        content: @Composable () -> Unit,
    ) = runDesktopComposeUiTest(width, height) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(2f)) {
                MaterialTheme(colorScheme = scheme) {
                    Surface(Modifier.fillMaxSize()) { content() }
                }
            }
        }
        waitForIdle()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        write(onRoot(), file)
    }

    private fun write(node: SemanticsNodeInteraction, file: File) {
        val bitmap = node.captureToImage().asSkiaBitmap()
        val data = Image.makeFromBitmap(bitmap).encodeToData(EncodedImageFormat.PNG)
            ?: error("PNG encoding failed for ${file.name}")
        file.writeBytes(data.bytes)
    }
}
