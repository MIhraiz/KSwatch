package io.github.mihraiz.kswatch.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import io.github.mihraiz.kswatch.ColorPickerBottomSheet
import io.github.mihraiz.kswatch.ColorPickerDefaults
import io.github.mihraiz.kswatch.ColorPickerDialog
import io.github.mihraiz.kswatch.ColorPickerState
import io.github.mihraiz.kswatch.RecentColorsStore
import io.github.mihraiz.kswatch.datastore.DataStoreRecentColorsStore
import io.github.mihraiz.kswatch.ext.toHex
import io.github.mihraiz.kswatch.ext.transparentBackground
import io.github.mihraiz.kswatch.pickers.CircleColorPicker
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import io.github.mihraiz.kswatch.pickers.RingColorPicker
import io.github.mihraiz.kswatch.pickers.SimpleRingColorPicker
import io.github.mihraiz.kswatch.rememberColorPickerState
import io.github.mihraiz.kswatch.rememberRecentColorsState
import okio.Path.Companion.toPath

// Every code block of the guide in documentation/pages, compiled as written.

@Composable
private fun quickStart() {
    val state = rememberColorPickerState(Color.Red)
    ClassicColorPicker(state = state)
    Box(Modifier.size(48.dp).background(state.color))
}

@Composable
private fun classicPicker() {
    val state = rememberColorPickerState(Color.Red)
    ClassicColorPicker(
        state = state,
        showAlphaBar = true,
    )
}

@Composable
private fun circlePicker() {
    val state = rememberColorPickerState(Color.Red)
    CircleColorPicker(
        state = state,
        showBrightnessBar = true,
        showAlphaBar = true,
        lightCenter = true,
    )
}

@Composable
private fun ringPicker() {
    val state = rememberColorPickerState(Color.Red)
    RingColorPicker(
        state = state,
        showLightnessBar = true,
        showDarknessBar = true,
        showAlphaBar = true,
        showColorPreview = true,
    )
}

@Composable
private fun simpleRingPicker() {
    val state = rememberColorPickerState(Color.Red)
    SimpleRingColorPicker(
        state = state,
        tracksCount = 5,
        sectorsCount = 24,
    )
}

@Composable
private fun pickersBare() {
    ClassicColorPicker(showAlphaBar = false, showPreview = false)
}

@Composable
private fun stateExternalWrite() {
    val state = rememberColorPickerState(Color(0xff2e8b57))
    ClassicColorPicker(state = state)
    Button(onClick = { state.color = Color(0xff123456) }) { Text("Set #123456") }
}

@Composable
private fun stateCallbacks() {
    val state = rememberColorPickerState()
    ClassicColorPicker(
        state = state,
        onColorChanged = { color -> println("changed to #${color.toHex()}") },
        onColorChangeFinished = { println("finished at #${state.color.toHex()}") },
    )
}

@Composable
private fun stateConstructor() {
    val state = rememberSaveable(saver = ColorPickerState.Saver) { ColorPickerState(Color.Blue) }
    CircleColorPicker(state = state)
}

@Composable
private fun stylingFactories() {
    ClassicColorPicker(
        style = ColorPickerDefaults.classicStyle(
            pickerShape = RoundedCornerShape(24.dp),
            selectorColor = Color.Cyan,
            slideBar = ColorPickerDefaults.slideBarStyle(thumbColor = Color.Cyan, height = 16.dp),
            swatchRow = ColorPickerDefaults.swatchRowStyle(shape = RoundedCornerShape(8.dp)),
        ),
    )
}

@Composable
private fun stylingCopy() {
    val style = ColorPickerDefaults.classicStyle().copy(pickerSize = 240.dp)
    ClassicColorPicker(style = style)
}

@Composable
private fun stylingNested() {
    val base = ColorPickerDefaults.ringStyle(ringWidth = 16.dp, previewRadius = 64.dp)
    RingColorPicker(style = base.copy(slideBar = base.slideBar.copy(thumbRadius = 8.dp)))
    SimpleRingColorPicker(style = ColorPickerDefaults.simpleRingStyle(colorWidth = 24.dp))
}

@Composable
private fun sizingFill() {
    ClassicColorPicker(modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth())
}

@Composable
private fun sizingFixed() {
    RingColorPicker(modifier = Modifier.width(320.dp))
}

@Composable
private fun containerFixedWidth() {
    ColorPickerDialog(show = true, onDismissRequest = { }) {
        ClassicColorPicker(modifier = Modifier.requiredWidth(240.dp))
    }
}

@Composable
private fun paletteAndRecents() {
    val palette = listOf(Color(0xfff44336), Color(0xff4caf50), Color(0xff2196f3))
    val recents = rememberRecentColorsState(maxSize = 8)
    ClassicColorPicker(
        palette = palette,
        paletteLabel = "Colors",
        recentColorsState = recents,
        recentColorsLabel = "Recent",
        onConfirm = { color -> println("picked #${color.toHex()}") },
    )
}

@Composable
private fun recentsManual() {
    val recents = rememberRecentColorsState()
    val state = rememberColorPickerState()
    ClassicColorPicker(state = state, recentColorsState = recents)
    Button(onClick = { recents.add(state.color) }) { Text("Remember") }
    Button(onClick = { recents.clear() }) { Text("Clear") }
}

@Composable
private fun persistenceDataStore(dataStore: DataStore<Preferences>) {
    val store = remember(dataStore) { DataStoreRecentColorsStore(dataStore) }
    val recents = rememberRecentColorsState(store = store)
    ClassicColorPicker(recentColorsState = recents, onConfirm = { })
}

@Composable
private fun persistenceKey(dataStore: DataStore<Preferences>) {
    val store = remember(dataStore) { DataStoreRecentColorsStore(dataStore, key = "background_recents") }
    val recents = rememberRecentColorsState(maxSize = 12, store = store)
    CircleColorPicker(recentColorsState = recents, onConfirm = { })
}

fun createRecentColorsDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { producePath().toPath() })

@Composable
private fun persistenceCustomStore() {
    val store = remember {
        object : RecentColorsStore {
            override suspend fun load(): List<Color> = emptyList()
            override suspend fun save(colors: List<Color>) { }
        }
    }
    val recents = rememberRecentColorsState(store = store)
    ClassicColorPicker(recentColorsState = recents)
}

@Composable
private fun containerDialog() {
    var show by remember { mutableStateOf(false) }
    val state = rememberColorPickerState()
    Button(onClick = { show = true }) { Text("Pick a color") }
    ColorPickerDialog(show = show, onDismissRequest = { show = false }) {
        RingColorPicker(state = state, onConfirm = { show = false })
    }
}

@Composable
private fun containerBottomSheet() {
    var show by remember { mutableStateOf(false) }
    val state = rememberColorPickerState()
    Button(onClick = { show = true }) { Text("Pick a color") }
    ColorPickerBottomSheet(show = show, onDismissRequest = { show = false }) {
        CircleColorPicker(state = state, onConfirm = { show = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorSheet() {
    var show by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    Button(onClick = { show = true }) { Text("Pick a color") }
    ColorPickerBottomSheet(
        show = show,
        onDismissRequest = { show = false },
        sheetState = sheetState,
        modifier = Modifier.testTag("color-sheet"),
    ) {
        ClassicColorPicker(onConfirm = { show = false })
    }
}

@Composable
private fun containerDialogOptions() {
    var show by remember { mutableStateOf(false) }
    ColorPickerDialog(
        show = show,
        onDismissRequest = { show = false },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
    ) {
        ClassicColorPicker(onConfirm = { show = false })
    }
}

@Composable
private fun hexFieldStyling() {
    ClassicColorPicker(
        style = ColorPickerDefaults.classicStyle(
            hexTextStyle = MaterialTheme.typography.bodyLarge,
            hexField = ColorPickerDefaults.hexFieldStyle(
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                    focusedLabelColor = MaterialTheme.colorScheme.tertiary,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ),
        ),
    )
}

@Composable
private fun hexFieldSlot() {
    ClassicColorPicker(
        hexField = { hexState ->
            TextField(
                state = hexState.textFieldState,
                label = { Text("Hex code") },
                prefix = { Text("#") },
                supportingText = { if (hexState.isError) Text("Enter 6 or 8 hex digits") },
                isError = hexState.isError,
                inputTransformation = hexState.inputTransformation,
                keyboardOptions = hexState.keyboardOptions,
                onKeyboardAction = hexState.onKeyboardAction,
                lineLimits = TextFieldLineLimits.SingleLine,
            )
        },
    )
}

@Composable
private fun hexFieldWrapped() {
    val style = ColorPickerDefaults.classicStyle()
    ClassicColorPicker(
        style = style,
        hexField = { hexState ->
            Column {
                ColorPickerDefaults.HexField(state = hexState, style = style.hexField, textStyle = style.hexTextStyle)
                TextButton(onClick = { hexState.textFieldState.setTextAndPlaceCursorAtEnd("ff2e8b57") }) {
                    Text("Reset")
                }
            }
        },
    )
}

@Composable
private fun accessibilityLabels() {
    val state = rememberColorPickerState()
    ClassicColorPicker(
        state = state,
        labels = ColorPickerDefaults.labels(
            colorArea = "Farbe",
            hue = "Farbton",
            saturation = "Sättigung",
            brightness = "Helligkeit",
            alpha = "Deckkraft",
            selectedColor = "Gewählte Farbe",
            increase = { channel -> "$channel erhöhen" },
            decrease = { channel -> "$channel verringern" },
            hexField = "Hex-Code",
            hexPlaceholder = "AARRGGBB",
            hexError = "6 oder 8 Hex-Ziffern eingeben",
        ),
    )
}

@Composable
private fun accessibilityDescribeColor() {
    val brand = mapOf(Color(0xffe53935) to "Signal red", Color(0xff1e88e5) to "Ocean blue")
    ClassicColorPicker(
        palette = brand.keys.toList(),
        labels = ColorPickerDefaults.labels(describeColor = { color -> brand[color] ?: "#" + color.toHex() }),
    )
}

@Composable
private fun accessibilitySwatchTarget() {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        ClassicColorPicker(palette = listOf(Color.Red, Color.Green, Color.Blue))
    }
}

@Composable
private fun localizingVisibleText() {
    ClassicColorPicker(
        paletteLabel = "Farben",
        recentColorsLabel = "Zuletzt verwendet",
        confirmLabel = "Auswählen",
        palette = listOf(Color.Red, Color.Green, Color.Blue),
        recentColorsState = rememberRecentColorsState(),
        onConfirm = { },
    )
}

@Composable
private fun extensionsColor() {
    val color = Color(0xffe1a1c1)
    val hex = color.toHex() //"ffe1a1c1"
    val prefixed = color.toHex(hexPrefix = true) //"#ffe1a1c1"
    val opaque = color.toHex(includeAlpha = false) //"e1a1c1"
}

@Composable
private fun extensionsTransparentBackground() {
    Box(
        modifier = Modifier
            .width(205.dp)
            .height(300.dp)
            .clip(RoundedCornerShape(32.dp))
            .transparentBackground(verticalBoxesAmount = 16)
            .background(Color.Cyan.copy(alpha = 0.2f))
    )
}
