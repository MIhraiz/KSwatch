package io.github.mihraiz.kswatch.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.ColorPickerBottomSheet
import io.github.mihraiz.kswatch.ColorPickerDefaults
import io.github.mihraiz.kswatch.ColorPickerDialog
import io.github.mihraiz.kswatch.ext.toHex
import io.github.mihraiz.kswatch.pickers.CircleColorPicker
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import io.github.mihraiz.kswatch.pickers.RingColorPicker
import io.github.mihraiz.kswatch.pickers.SimpleRingColorPicker
import io.github.mihraiz.kswatch.rememberColorPickerState
import io.github.mihraiz.kswatch.rememberRecentColorsState

@Composable
internal fun App() {
    var dark by rememberSaveable { mutableStateOf(false) }
    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                // The status bar and side insets sit outside the scroll, so nothing scrolls under the
                // status bar. The bottom inset sits inside, so content scrolls behind the navigation bar
                // and the last item still rests clear of it.
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Dark theme")
                    Switch(checked = dark, onCheckedChange = { dark = it })
                }

                val palette = remember {
                    listOf(
                        Color(0xfff44336), Color(0xffff9800), Color(0xffffeb3b), Color(0xff4caf50),
                        Color(0xff00bcd4), Color(0xff2196f3), Color(0xff9c27b0), Color(0x80000000),
                    )
                }
                val recents = rememberRecentColorsState()
                Button(onClick = { recents.clear() }) { Text("Clear recents") }

                // One column on a phone, two or more on tablets and desktop.
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Section("Classic") {
                        val state = rememberColorPickerState(Color(0xff2e8b57))
                        ClassicColorPicker(
                            modifier = PickerWidth,
                            state = state,
                            palette = palette,
                            recentColorsState = recents,
                            onConfirm = { },
                        )
                        SetFromOutside { state.color = Color(0xff123456) }
                    }

                    Section("Circle") {
                        val state = rememberColorPickerState(Color(0xff9370db))
                        var lightCenter by rememberSaveable { mutableStateOf(true) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Text("Light center")
                            Switch(checked = lightCenter, onCheckedChange = { lightCenter = it })
                        }
                        CircleColorPicker(
                            modifier = PickerWidth,
                            state = state,
                            lightCenter = lightCenter,
                            palette = palette,
                            recentColorsState = recents,
                            onConfirm = { },
                        )
                        SetFromOutside { state.color = Color(0xff123456) }
                    }

                    Section("Ring") {
                        val state = rememberColorPickerState(Color(0x80c71585))
                        RingColorPicker(
                            modifier = PickerWidth,
                            state = state,
                            palette = palette,
                            recentColorsState = recents,
                            onConfirm = { },
                        )
                        SetFromOutside { state.color = Color(0xff123456) }
                    }

                    Section("Simple ring") {
                        val state = rememberColorPickerState(Color(0xffff8000))
                        SimpleRingColorPicker(
                            modifier = PickerWidth,
                            state = state,
                            palette = palette,
                            recentColorsState = recents,
                            onConfirm = { },
                        )
                        SetFromOutside { state.color = Color(0xff123456) }
                    }

                    Section("Custom style") {
                        ClassicColorPicker(
                            modifier = PickerWidth,
                            style = ColorPickerDefaults.classicStyle(
                                pickerShape = RoundedCornerShape(24.dp),
                                selectorColor = Color.Cyan,
                                slideBar = ColorPickerDefaults.slideBarStyle(thumbColor = Color.Cyan, height = 16.dp),
                                swatchRow = ColorPickerDefaults.swatchRowStyle(shape = RoundedCornerShape(8.dp)),
                            ),
                            palette = palette,
                        )
                    }

                    Section("Containers") {
                        val dialogState = rememberColorPickerState(Color(0xff2e8b57))
                        var showDialog by rememberSaveable { mutableStateOf(false) }
                        var showSheet by rememberSaveable { mutableStateOf(false) }
                        var picked by remember { mutableStateOf<Color?>(null) }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Button(onClick = { showDialog = true }) { Text("Open dialog") }
                            Button(onClick = { showSheet = true }) { Text("Open bottom sheet") }
                        }
                        Text(picked?.let { "Picked #${it.toHex()}" } ?: "Nothing picked yet")
                        ColorPickerDialog(show = showDialog, onDismissRequest = { showDialog = false }) {
                            RingColorPicker(
                                state = dialogState,
                                palette = palette,
                                recentColorsState = recents,
                                onConfirm = { picked = it; showDialog = false },
                            )
                        }
                        ColorPickerBottomSheet(show = showSheet, onDismissRequest = { showSheet = false }) {
                            CircleColorPicker(
                                state = dialogState,
                                palette = palette,
                                recentColorsState = recents,
                                onConfirm = { picked = it; showSheet = false },
                            )
                        }
                    }

                    Section("Drag performance") { PerformanceDemo() }
                }
            }
        }
    }
}

/** Every inline picker and section fills the width up to 360 dp. The cap comes first. */
private val PickerWidth = Modifier.widthIn(max = 360.dp).fillMaxWidth()

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = PickerWidth,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun SetFromOutside(onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) { Text("Set #123456 from outside") }
}

/** Reports the recomposer's change count across one drag; a host-side counter cannot see inside the picker. */
@Composable
private fun PerformanceDemo() {
    val state = rememberColorPickerState(Color(0xff2e8b57))      // never read in composition here
    var lastDrag by remember { mutableStateOf<Long?>(null) }
    val startCount = remember { longArrayOf(-1L) }
    fun total(): Long = Recomposer.runningRecomposers.value.sumOf { it.changeCount }
    Text(lastDrag?.let { "Recompositions during last drag: $it" } ?: "Drag inside the picker, then release")
    ClassicColorPicker(
        modifier = PickerWidth,
        state = state,
        showPreview = false,
        onColorChanged = { if (startCount[0] < 0) startCount[0] = total() },
        onColorChangeFinished = {
            if (startCount[0] >= 0) {
                lastDrag = total() - startCount[0]
                startCount[0] = -1L
            }
        },
    )
}
