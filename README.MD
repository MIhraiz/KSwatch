<p align="center">
  <img src="assets/logo/kswatch-social-preview.svg" alt="KSwatch logo, a K symbol made of colored swatches, next to the tagline &quot;Color pickers for Compose Multiplatform&quot; and a ring of color swatches" width="100%">
</p>

# KSwatch

KSwatch started as a fork of [Color-Picker-KMP](https://github.com/MohammedAlaaMorsi/Color-Picker-KMP), which was inspired by [compose-color-picker](https://github.com/mhssn95/compose-color-picker).

![colorPickers](assets/colorPickers.png)

![colorPickersDark](assets/colorPickersDark.png)

# Contents

- [Download](#download)
- [Quick start](#quick-start)
- [The four pickers](#the-four-pickers)
- [State](#state)
- [Styling](#styling)
- [Palette and recent colors](#palette-and-recent-colors)
- [Persistence](#persistence)
- [Sizing](#sizing)
- [Containers](#containers)
- [Accessibility and keyboard](#accessibility-and-keyboard)
- [Localizing](#localizing)
- [Useful extensions](#useful-extensions)
- [Running the sample](#running-the-sample)
- [Breaking changes compared to Color-Picker-KMP](#breaking-changes-compared-to-color-picker-kmp)
- [License](#license)

# Download

Both modules are published to Maven Central. Add them to the `commonMain` dependencies of a multiplatform module, or to
the dependencies of a single-platform module:

```kotlin
implementation("io.github.mihraiz:kswatch:1.0.0")

// optional: DataStore backed recent colors
implementation("io.github.mihraiz:kswatch-datastore:1.0.0")
```

| Module | What it contains | Targets |
|---|---|---|
| `kswatch` | the pickers, the dialog and sheet containers, styles, recent colors | Android, JVM (desktop), iOS (`iosArm64`, `iosSimulatorArm64`), macOS (`macosArm64`), JS and Wasm JS |
| `kswatch-datastore` | `DataStoreRecentColorsStore`, which keeps recent colors in a preferences DataStore | Android, JVM, iOS (`iosArm64`, `iosSimulatorArm64`) and macOS (`macosArm64`) |

Requirements:

- Version 1.0.0 is built with Kotlin 2.4.10 and Compose Multiplatform 1.11.1. Use these versions or newer in your project.
- Android: `minSdk` 29 or higher.
- JVM: Java 11 or newer.
- `kswatch` brings Compose runtime, UI and Material 3 with it, because their types appear in its API. The pickers and the
  containers take their default colors and text styles from `MaterialTheme`.
- `kswatch-datastore` brings `androidx.datastore:datastore-preferences-core` 1.3.0 with it, so you can create the
  DataStore without another dependency.

The pickers live in the package `io.github.mihraiz.kswatch.pickers`, the extensions in `io.github.mihraiz.kswatch.ext`, and
everything else in `io.github.mihraiz.kswatch`. No opt-in annotation is needed, except for the bottom sheet overload that
takes a `SheetState` (see [Containers](#containers)).

# Quick start

```kotlin
val state = rememberColorPickerState(Color.Red)
ClassicColorPicker(state = state)
Box(Modifier.size(48.dp).background(state.color))
```

`state` holds the current color and is the single source of truth. Reading `state.color` in composition subscribes to
changes; the pickers themselves read it only while drawing, so dragging does not recompose them.

# The four pickers

Every picker takes its own state, behavior toggles, a style, and the shared palette, recent colors, preview and confirm parameters.
Every behavior toggle shown below is at its default value.

**Classic**

```kotlin
val state = rememberColorPickerState(Color.Red)
ClassicColorPicker(
    state = state,
    showAlphaBar = true,
)
```

**Circle**

```kotlin
val state = rememberColorPickerState(Color.Red)
CircleColorPicker(
    state = state,
    showBrightnessBar = true,
    showAlphaBar = true,
    lightCenter = true,
)
```

![circleColorPickers](assets/circleColorPicker.png)

**Ring**

```kotlin
val state = rememberColorPickerState(Color.Red)
RingColorPicker(
    state = state,
    showLightnessBar = true,
    showDarknessBar = true,
    showAlphaBar = true,
    showColorPreview = true,
)
```

**Simple ring**

```kotlin
val state = rememberColorPickerState(Color.Red)
SimpleRingColorPicker(
    state = state,
    tracksCount = 5,
    sectorsCount = 24,
)
```

The simple ring offers a fixed set of colors, so a seeded color snaps to the nearest cell and alpha is not represented.
When many tracks do not fit the picker size at the configured `colorWidth`, the tracks are made narrower so that all of them stay inside the ring.

**Parameters shared by all four pickers**

| Parameter | Default | Meaning |
|---|---|---|
| `modifier` | `Modifier` | Applied to the whole picker; a width given here sizes the picker (see [Sizing](#sizing)). |
| `state` | `rememberColorPickerState()` (red) | Holds the current color (see [State](#state)). |
| `style` | `ColorPickerDefaults.classicStyle()`, `circleStyle()`, `ringStyle()` or `simpleRingStyle()` | Appearance (see [Styling](#styling)). |
| `labels` | `ColorPickerDefaults.labels()` | Text read by accessibility services (see [Localizing](#localizing)). |
| `palette` | empty | Colors shown as tappable swatches; the row is hidden when the list is empty. |
| `paletteLabel` | `"Colors"` | Heading above the palette; an empty string hides the heading. |
| `recentColorsState` | `null` | Recently used colors; the row is hidden when this is `null` or the list is empty. |
| `recentColorsLabel` | `"Recent"` | Heading above the recent colors; an empty string hides the heading. |
| `showPreview` | `true` | Shows a swatch of the current color and its hex code, for example `#ffff0000`. |
| `confirmLabel` | `"Select"` | Text of the confirm button. |
| `onConfirm` | `null` | When set, a confirm button is shown; see [State](#state). |
| `onColorChanged` | `null` | Runs on every change made through the picker. |
| `onColorChangeFinished` | `null` | Runs when one change gesture ends. |

The palette, recent colors, preview and confirm button are drawn below the picker in this order. A bare picker without them:

```kotlin
ClassicColorPicker(showAlphaBar = false, showPreview = false)
```

# State

Writing `state.color` from outside repositions the picker:

```kotlin
val state = rememberColorPickerState(Color(0xff2e8b57))
ClassicColorPicker(state = state)
Button(onClick = { state.color = Color(0xff123456) }) { Text("Set #123456") }
```

`onColorChanged` runs on every change made through the picker. `onColorChangeFinished` runs when a drag or tap on the picker, a bar or a swatch ends:

```kotlin
val state = rememberColorPickerState()
ClassicColorPicker(
    state = state,
    onColorChanged = { color -> println("changed to #${color.toHex()}") },
    onColorChangeFinished = { println("finished at #${state.color.toHex()}") },
)
```

`rememberColorPickerState` survives configuration changes and process recreation, including alpha.

The three callbacks in detail:

| Callback | Runs | Does not run |
|---|---|---|
| `onColorChanged(color)` | Every time the picker sets a different color: dragging or tapping the picker or a bar, tapping a swatch, a key press, an accessibility action. | When you write `state.color` yourself, or when the new color equals the current one. |
| `onColorChangeFinished()` | Once at the end of a change: the finger or mouse button is lifted (or a parent takes over the gesture), a swatch is tapped (also one with the current color), a key that changed the value is released, an accessibility action is done. | When you write `state.color` yourself, or when the confirm button is pressed. |
| `onConfirm(color)` | When the confirm button is pressed, with the current color. The button exists only while `onConfirm` is set. Before `onConfirm` runs, the color is added to `recentColorsState`, if one is passed. | It does not close a dialog or sheet; do that in the callback. |

`onColorChanged` may run many times per second while dragging. Use it for live previews and `onColorChangeFinished` or
`onConfirm` for expensive work such as saving.

You can also create the state yourself, for example to keep it in a class that lives longer than the screen. A state
created this way is not saved across process recreation unless you save it, and `ColorPickerState.Saver` does that for
`rememberSaveable`:

```kotlin
val state = rememberSaveable(saver = ColorPickerState.Saver) { ColorPickerState(Color.Blue) }
CircleColorPicker(state = state)
```

Several pickers can share one state; all of them follow it.

# Styling

Each picker takes exactly its own style type. Create it with `ColorPickerDefaults` and adjust nested styles with the matching factories.
Defaults follow `MaterialTheme`, in light and dark.

```kotlin
ClassicColorPicker(
    style = ColorPickerDefaults.classicStyle(
        pickerShape = RoundedCornerShape(24.dp),
        selectorColor = Color.Cyan,
        slideBar = ColorPickerDefaults.slideBarStyle(thumbColor = Color.Cyan, height = 16.dp),
        swatchRow = ColorPickerDefaults.swatchRowStyle(shape = RoundedCornerShape(8.dp)),
    ),
)
```

Styles are immutable; `copy()` adjusts single attributes, here the preferred size:

```kotlin
val style = ColorPickerDefaults.classicStyle().copy(pickerSize = 240.dp)
ClassicColorPicker(style = style)
```

Nested styles have `copy()` as well. The style classes have no public constructor; start from a `ColorPickerDefaults` factory.
The factories read `MaterialTheme`, so call them inside a composable:

```kotlin
val base = ColorPickerDefaults.ringStyle(ringWidth = 16.dp, previewRadius = 64.dp)
RingColorPicker(style = base.copy(slideBar = base.slideBar.copy(thumbRadius = 8.dp)))
SimpleRingColorPicker(style = ColorPickerDefaults.simpleRingStyle(colorWidth = 24.dp))
```

All style attributes and their defaults:

| Factory | Parameter | Default | Meaning |
|---|---|---|---|
| `classicStyle` | `pickerSize` | 200 dp | Preferred size of the square color area (see [Sizing](#sizing)). |
| | `pickerShape` | `RoundedCornerShape(8.dp)` | Shape the color area is clipped to. |
| `circleStyle` | `pickerSize` | 200 dp | Preferred diameter of the color wheel. |
| `ringStyle` | `pickerSize` | 200 dp | Preferred outer diameter of the hue ring. |
| | `ringWidth` | 10 dp | Stroke width of the hue ring, given for `pickerSize`. |
| | `previewRadius` | 80 dp | Radius of the color preview inside the ring, given for `pickerSize`; it never reaches past the ring. |
| `simpleRingStyle` | `pickerSize` | 280 dp | Preferred size of the picker. |
| | `colorWidth` | 20 dp | Width of one color track, given for `pickerSize`. |
| `classicStyle`, `circleStyle`, `ringStyle` | `selectorColor` | white | Ring color of the round selector. |
| | `slideBar` | `slideBarStyle()` | Style of the bars below the picker. |
| all four | `swatchRow` | `swatchRowStyle()` | Style of the palette and recent colors rows. |
| | `hexTextStyle` | `MaterialTheme.typography.bodyMedium` in a monospace font | Text style of the hex code in the preview row. |
| `slideBarStyle` | `thumbColor` | white | Fill of the draggable thumb. |
| | `thumbRadius` | 6 dp | Radius of the thumb. |
| | `height` | 22 dp | Height of a bar. |
| | `shape` | `RoundedCornerShape(100)` (pill) | Shape a bar is clipped to. |
| | `borderColor` | `MaterialTheme.colorScheme.outlineVariant` | Outline of a bar. |
| | `borderWidth` | 1 dp | Width of the outline. |
| `swatchRowStyle` | `size` | 32 dp | Drawn size of one swatch. |
| | `shape` | `CircleShape` | Shape of a swatch. |
| | `spacing` | 2 dp | Space between swatches, across and between rows. |
| | `borderColor` | `MaterialTheme.colorScheme.outlineVariant` | Outline of a swatch and of the preview swatch. |
| | `borderWidth` | 1 dp | Width of that outline. |
| | `labelTextStyle` | `MaterialTheme.typography.labelMedium` | Text style of the "Colors" and "Recent" headings. |

The simple ring has no bars and no round selector, so its style has no `selectorColor` and no `slideBar`. All four style
types implement the sealed interface `ColorPickerStyle`, which exposes the two shared attributes `swatchRow` and
`hexTextStyle`.

# Palette and recent colors

A palette is a list of tappable swatches that wraps inside the picker width. Recent colors appear when a `RecentColorsState` is passed and
are added only when the user confirms with the confirm button. A tap on a swatch selects the color and counts as a finished change.

```kotlin
val palette = listOf(Color(0xfff44336), Color(0xff4caf50), Color(0xff2196f3))
val recents = rememberRecentColorsState(maxSize = 8)
ClassicColorPicker(
    palette = palette,
    paletteLabel = "Colors",
    recentColorsState = recents,
    recentColorsLabel = "Recent",
    onConfirm = { color -> println("picked #${color.toHex()}") },
)
```

Without a confirm button, add colors yourself. The library never clears the list; call `clear()`.

```kotlin
val recents = rememberRecentColorsState()
val state = rememberColorPickerState()
ClassicColorPicker(state = state, recentColorsState = recents)
Button(onClick = { recents.add(state.color) }) { Text("Remember") }
Button(onClick = { recents.clear() }) { Text("Clear") }
```

How the list behaves:

- `recents.colors` is the list, newest first. Reading it in composition subscribes to changes.
- `add(color)` puts the color first and removes an equal color further down, so a color appears only once. The list is
  then cut to `maxSize` (default 8, must be greater than zero).
- `clear()` empties the list in memory and in the store.
- Call `add` and `clear` from the UI thread.
- Several pickers can show the same `RecentColorsState`.

# Persistence

By default recents live in memory for the process: `rememberRecentColorsState()` uses `InMemoryRecentColorsStore`, which is
shared by the whole app, so the list survives navigation and configuration changes but not the end of the process. Pass a
store to keep them longer. Two states on the same store do not observe
each other: the changes of each state are merged into what is stored. Truly simultaneous saves from two states may still race, so share
one state where possible. A store that fails to load or save is tolerated: the in-memory list stays valid and the stored history is never
overwritten with an incomplete list.

With the optional `kswatch-datastore` module, hand it a `DataStore<Preferences>` you own:

```kotlin
val store = remember(dataStore) { DataStoreRecentColorsStore(dataStore) }
val recents = rememberRecentColorsState(store = store)
ClassicColorPicker(recentColorsState = recents, onConfirm = { })
```

The colors are stored as one text entry under the key `"recent_colors"`. Pass another `key` to keep several lists in the
same DataStore; entries that cannot be read are skipped:

```kotlin
val store = remember(dataStore) { DataStoreRecentColorsStore(dataStore, key = "background_recents") }
val recents = rememberRecentColorsState(maxSize = 12, store = store)
CircleColorPicker(recentColorsState = recents, onConfirm = { })
```

**Creating the DataStore on each platform**

Create the DataStore once and keep that one instance for the whole process, for example in your dependency injection
setup or in a top-level property. DataStore does not allow two instances for the same file at the same time, so do not
create it inside a composable. The file name must end with `.preferences_pb`. A shared helper in `commonMain`
(`toPath` is `okio.Path.Companion.toPath`; okio comes with DataStore):

```kotlin
fun createRecentColorsDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { producePath().toPath() })
```

Android, in `androidMain`, with an application `Context`:

```kotlin
fun createAndroidDataStore(context: Context): DataStore<Preferences> = createRecentColorsDataStore {
    context.filesDir.resolve("kswatch.preferences_pb").absolutePath
}
```

Desktop (JVM), in `jvmMain`. Choose a folder that belongs to your app:

```kotlin
fun createDesktopDataStore(): DataStore<Preferences> = createRecentColorsDataStore {
    File(System.getProperty("user.home"), ".myapp/kswatch.preferences_pb").absolutePath
}
```

iOS, in `iosMain`. On macOS, use the same approach in `macosMain`:

```kotlin
@OptIn(ExperimentalForeignApi::class)
fun createAppleDataStore(): DataStore<Preferences> = createRecentColorsDataStore {
    val documents = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    requireNotNull(documents).path + "/kswatch.preferences_pb"
}
```

`kswatch-datastore` is not available for JS and Wasm JS. In a web app, implement `RecentColorsStore` yourself, for example
on top of the browser's local storage.

Or implement the two-function interface yourself:

```kotlin
val store = remember {
    object : RecentColorsStore {
        override suspend fun load(): List<Color> = emptyList()
        override suspend fun save(colors: List<Color>) { }
    }
}
val recents = rememberRecentColorsState(store = store)
ClassicColorPicker(recentColorsState = recents)
```

`load()` returns the stored colors and `save(colors)` replaces them, both newest first. Both may be called from a
background thread. Keep the store instance stable (as with `remember` above); a new instance creates a new
`RecentColorsState`.

# Sizing

`pickerSize` in each style is the preferred size: without a modifier, a picker is exactly that wide and its canvas is a square of
that size. A width given through the modifier or by a narrower parent sizes the whole picker instead, canvas included. To fill the
available width up to a limit:

```kotlin
ClassicColorPicker(modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth())
```

A fixed size:

```kotlin
RingColorPicker(modifier = Modifier.width(320.dp))
```

Ring width, preview radius and track width are given for `pickerSize` and scale with the picker; bars, selector, swatches, the
preview swatch and text keep their size.

# Containers

Any picker can be placed in a dialog or a modal bottom sheet. Wire the picker's `onConfirm` to your dismiss logic. Content taller
than the window scrolls vertically; a touch that starts on a picker canvas or bar always picks; scroll by dragging outside them.

The content is laid out at the container's content width: the available width minus 24 dp padding per side, at most 360 dp, and
at most half the available height (but not below 160 dp for that reason). The dialog does not use the platform default width; it
keeps a 24 dp margin to the window edges. The sheet keeps its content clear of the system bars and display cutouts. To keep a
fixed width inside a container, give the picker a required width:

```kotlin
ColorPickerDialog(show = true, onDismissRequest = { }) {
    ClassicColorPicker(modifier = Modifier.requiredWidth(240.dp))
}
```

![containers](assets/containers.png)

```kotlin
var show by remember { mutableStateOf(false) }
val state = rememberColorPickerState()
Button(onClick = { show = true }) { Text("Pick a color") }
ColorPickerDialog(show = show, onDismissRequest = { show = false }) {
    RingColorPicker(state = state, onConfirm = { show = false })
}
```

```kotlin
var show by remember { mutableStateOf(false) }
val state = rememberColorPickerState()
Button(onClick = { show = true }) { Text("Pick a color") }
ColorPickerBottomSheet(show = show, onDismissRequest = { show = false }) {
    CircleColorPicker(state = state, onConfirm = { show = false })
}
```

Both containers take a `modifier`, applied to the dialog surface or to the sheet. The sheet animates out when `show` becomes
false; to drive it from your own `SheetState`, pass one to the experimental overload. That overload needs
`@OptIn(ExperimentalMaterial3Api::class)` and lets you read `sheetState.isVisible` or hide the sheet from a coroutine. Setting
`show` back to true while the sheet is animating out expands it again.

```kotlin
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
```

By default both containers use `MaterialTheme.colorScheme.surface` and set the content color to match, so a dark theme needs no overrides.

| Parameter | Dialog default | Sheet default | Meaning |
|---|---|---|---|
| `show` | required | required | Whether the container is shown. |
| `onDismissRequest` | required | required | Runs when the user taps outside, presses back or swipes the sheet down. Set `show` to false here. |
| `modifier` | `Modifier` | `Modifier` | Applied to the dialog surface or to the sheet. |
| `properties` | `DialogProperties(usePlatformDefaultWidth = false)` | not available | Dialog behavior. |
| `sheetState` | not available | required in the experimental overload | Your own `SheetState`. The overload without it uses `rememberModalBottomSheetState(skipPartiallyExpanded = true)`. |
| `containerColor` | `MaterialTheme.colorScheme.surface` | `MaterialTheme.colorScheme.surface` | Background color. |
| `shape` | `RoundedCornerShape(32.dp)` | `BottomSheetDefaults.ExpandedShape` | Shape of the dialog surface or the sheet. |
| `content` | required | required | The picker, and anything else you want to show. |

When you pass your own `DialogProperties`, keep `usePlatformDefaultWidth = false` to keep the 24 dp margin. With
`usePlatformDefaultWidth = true` the platform limits the width and no margin is added.

```kotlin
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
```

The sheet without a `sheetState` parameter always opens fully expanded.

# Accessibility and keyboard

Every picker works with screen readers and a keyboard. Each slide bar and the ring canvas is announced as a slider (name, value,
range) that accessibility services can adjust. The color area of the classic, circle and simple ring pickers is announced with
the selected color as its state and offers four actions that move a big step up and down on each axis. Swatches are buttons
named after their color, and the section labels are headings.

Focus arrives through Tab, a D-pad or an accessibility service, and the focused control shows a black and white ring. A key that
cannot change the value is not consumed, so a D-pad can always leave a control.

| Key | Slide bar and ring canvas | Color area |
|---|---|---|
| Right / Left | one step up / down | horizontal axis, one step |
| Up / Down | not handled | vertical axis, one step |
| Shift + arrow | big step | big step |
| Page Up / Page Down | big step | not handled |
| Home / End | minimum / maximum, except on the ring canvas (it wraps) | not handled |

A step is 1% (one degree on a hue control) and a big step is 10% (30 degrees); on the simple ring both are one cell. The ring
canvas and the hue axis of the circle and simple ring areas wrap around; the classic hue bar stops at its ends. Right always
increases a value, also in a right-to-left layout.

Palette and recent swatches keep their drawn size but are laid out in cells of at least 48 dp, so they are easy to hit. To keep
the compact grid, provide a zero minimum:

```kotlin
CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
    ClassicColorPicker(palette = listOf(Color.Red, Color.Green, Color.Blue))
}
```

# Localizing

The pickers show only three texts on screen, and each is a parameter of the picker: `paletteLabel` (default `"Colors"`),
`recentColorsLabel` (default `"Recent"`) and `confirmLabel` (default `"Select"`). The hex code is not translated.

```kotlin
ClassicColorPicker(
    paletteLabel = "Farben",
    recentColorsLabel = "Zuletzt verwendet",
    confirmLabel = "Auswählen",
    palette = listOf(Color.Red, Color.Green, Color.Blue),
    recentColorsState = rememberRecentColorsState(),
    onConfirm = { },
)
```

Everything else an accessibility service reads comes from `labels`, a `ColorPickerLabels`. None of it is shown on screen.
The palette and recent colors headings are read as headings, and the confirm button with its `confirmLabel`.

| Label | Default | Read for |
|---|---|---|
| `colorArea` | `"Color"` | The two-dimensional color area of the classic, circle and simple ring pickers. |
| `hue` | `"Hue"` | The hue bar, the hue ring and the hue axis of a color area. |
| `saturation` | `"Saturation"` | A saturation bar or axis; on the ring picker, the lightness bar. |
| `brightness` | `"Brightness"` | A brightness bar or axis; on the ring picker, the darkness bar. |
| `alpha` | `"Opacity"` | The alpha bar. |
| `selectedColor` | `"Selected color"` | The preview swatch. |
| `increase` | `"Increase <channel>"` | The actions that increase a channel, given the channel's name. |
| `decrease` | `"Decrease <channel>"` | The actions that decrease a channel, given the channel's name. |
| `describeColor` | `"#"` + hex code | The state of the color area, and every swatch. |

The defaults are English; pass your own strings to localize:

```kotlin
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
    ),
)
```

`describeColor` names a color for swatches and for the color area, for example from a brand palette:

```kotlin
val brand = mapOf(Color(0xffe53935) to "Signal red", Color(0xff1e88e5) to "Ocean blue")
ClassicColorPicker(
    palette = brand.keys.toList(),
    labels = ColorPickerDefaults.labels(describeColor = { color -> brand[color] ?: "#" + color.toHex() }),
)
```

The labels have `copy()` too, so you can change one text and keep the other defaults:
`ColorPickerDefaults.labels().copy(alpha = "Transparency")`.

# Useful extensions

`Color.toHex()` returns the color as lower case hex digits, two per channel, in the order alpha, red, green, blue.
`hexPrefix` (default `false`) adds a `#`, and `includeAlpha = false` (default `true`) leaves out the alpha digits:

```kotlin
val color = Color(0xffe1a1c1)
val hex = color.toHex() //"ffe1a1c1"
val prefixed = color.toHex(hexPrefix = true) //"#ffe1a1c1"
val opaque = color.toHex(includeAlpha = false) //"e1a1c1"
```

`Modifier.transparentBackground` draws a transparent effect background (a white and gray checkerboard) behind your composable
element. `verticalBoxesAmount` (default 10) is the number of boxes in one column; zero or less draws plain white:

```kotlin
Box(
    modifier = Modifier
        .width(205.dp)
        .height(300.dp)
        .clip(RoundedCornerShape(32.dp))
        .transparentBackground(verticalBoxesAmount = 16)
        .background(Color.Cyan.copy(alpha = 0.2f))
)
```

![transparentBackground](assets/transparentBackground.png)

# Running the sample

 - Desktop: `./gradlew :sample:composeApp:run`
 - Android: `./gradlew :sample:androidApp:assembleDebug`
 - iOS: open `sample/iosApp/iosApp.xcodeproj` in Xcode and run the standard configuration

Requires JDK 17 or newer. Add a `local.properties` file to the project root with the path to the Android SDK.

# Breaking changes compared to Color-Picker-KMP

- `ColorPicker` and `ColorPickerType` are removed in favor of four composables: `ClassicColorPicker`, `CircleColorPicker`, `RingColorPicker` and `SimpleRingColorPicker`.
- `initialColor` is replaced by `ColorPickerState`.
- Visual parameters (`ringWidth`, `previewRadius`, `colorWidth`) moved into the styles.
- `ColorPickerDialog` is now a generic container with a content slot.
- A width given through a picker's `modifier` sizes the whole picker, canvas included; `pickerSize` is the preferred size.
- The dialog and the sheet lay their content out at a fixed content width and stretch it to that width; the dialog no longer
  uses the platform default width by default.
- Package and coordinates changed.
- `iosX64` is dropped and CocoaPods is not provided.
- `Color.red()`, `green()`, `blue()`, `alpha()` and `argb()` are no longer public; use `Color.toArgb()`.
- `@ExperimentalComposeUiApi` is no longer required to call the pickers or the dialog.

How to move code over:

| Color-Picker-KMP | KSwatch |
|---|---|
| `io.github.mohammedalaamorsi:colorpicker` | `io.github.mihraiz:kswatch` |
| package `io.github.mohammedalaamorsi.colorpicker` | `io.github.mihraiz.kswatch`, pickers in `.pickers`, extensions in `.ext` |
| `ColorPicker(type = ColorPickerType.Classic(showAlphaBar = true)) { color = it }` | `ClassicColorPicker(showAlphaBar = true, onColorChanged = { color = it })` |
| `ColorPickerType.Circle(...)`, `.Ring(...)`, `.SimpleRing(...)` | `CircleColorPicker(...)`, `RingColorPicker(...)`, `SimpleRingColorPicker(...)` with the same toggles |
| `initialColor = c` | `state = rememberColorPickerState(c)` |
| `onPickedColor = { }` on `ColorPicker` | `onColorChanged = { }`, or read `state.color` |
| `ColorPicker(type = ColorPickerType.Ring(ringWidth = 10.dp, previewRadius = 80.dp))` | `RingColorPicker(style = ColorPickerDefaults.ringStyle(ringWidth = 10.dp, previewRadius = 80.dp))` |
| `ColorPickerType.SimpleRing(colorWidth = 20.dp)` | `SimpleRingColorPicker(style = ColorPickerDefaults.simpleRingStyle(colorWidth = 20.dp))` |
| `ColorPickerDialog(show, onDismissRequest, properties, type, onPickedColor)` | `ColorPickerDialog(show, onDismissRequest) { ClassicColorPicker(onConfirm = { ... }) }`; the picker's `onConfirm` replaces `onPickedColor` |
| `DialogProperties()` as the dialog default | `DialogProperties(usePlatformDefaultWidth = false)` |

# License

KSwatch is a fork of Color-Picker-KMP by Mohammed Alaa. The original code keeps its copyright notice; the changes and
new code since the fork are copyright Mohammad Ihraiz. Both are released under the Apache 2.0 license. See
[LICENSE](LICENSE) for the full text.

```
Copyright 2024 Mohammed Alaa
Copyright 2026 Mohammad Ihraiz

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
