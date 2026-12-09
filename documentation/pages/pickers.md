# Pickers

## The four pickers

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
| `modifier` | `Modifier` | Applied to the whole picker; a width given here sizes the picker (see [Sizing](styling.md#sizing)). |
| `state` | `rememberColorPickerState()` (red) | Holds the current color (see [State](pickers.md#state)). |
| `style` | `ColorPickerDefaults.classicStyle()`, `circleStyle()`, `ringStyle()` or `simpleRingStyle()` | Appearance (see [Styling](styling.md)). |
| `labels` | `ColorPickerDefaults.labels()` | Text read by accessibility services (see [Localizing](localization.md)). |
| `palette` | empty | Colors shown as tappable swatches; the row is hidden when the list is empty. |
| `paletteLabel` | `"Colors"` | Heading above the palette; an empty string hides the heading. |
| `recentColorsState` | `null` | Recently used colors; the row is hidden when this is `null` or the list is empty. |
| `recentColorsLabel` | `"Recent"` | Heading above the recent colors; an empty string hides the heading. |
| `showPreview` | `true` | Shows a swatch of the current color and its hex code, for example `#ffff0000`. |
| `confirmLabel` | `"Select"` | Text of the confirm button. |
| `onConfirm` | `null` | When set, a confirm button is shown; see [State](pickers.md#state). |
| `onColorChanged` | `null` | Runs on every change made through the picker. |
| `onColorChangeFinished` | `null` | Runs when one change gesture ends. |

The palette, recent colors, preview and confirm button are drawn below the picker in this order. A bare picker without them:

```kotlin
ClassicColorPicker(showAlphaBar = false, showPreview = false)
```

## State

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
