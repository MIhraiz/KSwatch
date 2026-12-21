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
| `labels` | `ColorPickerDefaults.labels()` | Text read by accessibility services and shown by the hex field (see [Localizing](localization.md)). |
| `palette` | empty | Colors shown as tappable swatches; the row is hidden when the list is empty. |
| `paletteLabel` | `"Colors"` | Heading above the palette; an empty string hides the heading. |
| `recentColorsState` | `null` | Recently used colors; the row is hidden when this is `null` or the list is empty. |
| `recentColorsLabel` | `"Recent"` | Heading above the recent colors; an empty string hides the heading. |
| `showPreview` | `true` | Shows a swatch of the current color and an editable field with its hex code, for example `#ffff0000` (see [Hex field](pickers.md#hex-field)). |
| `hexField` | `ColorPickerDefaults.HexField` | The field for the hex code, see [Your own hex field](pickers.md#your-own-hex-field). |
| `confirmLabel` | `"Select"` | Text of the confirm button. |
| `onConfirm` | `null` | When set, a confirm button is shown; see [State](pickers.md#state). |
| `onColorChanged` | `null` | Runs on every change made through the picker. |
| `onColorChangeFinished` | `null` | Runs when one change gesture ends. |

The palette, recent colors, preview and confirm button are drawn below the picker in this order. A bare picker without them:

```kotlin
ClassicColorPicker(showAlphaBar = false, showPreview = false)
```

## Hex field

The preview row shows the current color as `#aarrggbb` in a Material 3 `OutlinedTextField`. Type or paste a code to
change the color:

- `RRGGBB` and `AARRGGBB` are accepted, in either case. The `#` is always there and is not part of the text; a typed or
  pasted `#` is dropped.
- Only hex digits can be entered, at most eight. An edit that would lead to more is ignored.
- The color changes as soon as the code is complete. Six digits keep the current alpha.
- When the text is not a complete code, the color stays unchanged. One second after the last edit, the field shows its
  error colors and a message below it. The next edit clears them.
- Enter, or leaving the field, shows the current color again as `#aarrggbb`.

The field works the same way with `showAlphaBar = false`. Its shape and colors are part of the
[style](styling.md#hex-field), and its label, placeholder and message are part of the [labels](localization.md).

### Your own hex field

The `hexField` parameter replaces the field. It gets a `HexFieldState`, which fits every text field that takes a
`TextFieldState`, such as the filled Material 3 `TextField`:

```kotlin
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
```

| `HexFieldState` | Meaning |
|---|---|
| `textFieldState` | The digits of the code, without `#`. |
| `inputTransformation` | Keeps the text to hex digits, at most eight. |
| `keyboardOptions` | A keyboard for codes, without autocorrect and with a Done key. |
| `onKeyboardAction` | Shows the current color again on Enter. |
| `isError` | True one second after the last edit when the text is not a complete code. |

Validation, live updates, the callbacks and showing the current color after leaving the field work with any field. Draw the
`#` yourself, and pass `inputTransformation`, or the field accepts any text.

`ColorPickerDefaults.HexField` is the built-in field. Use it to put something next to it. It takes the whole width it is
offered, so give it `Modifier.weight(1f)` in a `Row`. It does not know the style and labels of the picker, so pass them if you
changed them:

```kotlin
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
```

## State

Writing `state.color` from outside repositions the picker:

```kotlin
val state = rememberColorPickerState(Color(0xff2e8b57))
ClassicColorPicker(state = state)
Button(onClick = { state.color = Color(0xff123456) }) { Text("Set #123456") }
```

`onColorChanged` runs on every change made through the picker, also while a hex code is typed. `onColorChangeFinished` runs when a drag or tap on the picker, a bar or a swatch ends. After typing changed the color, it runs on Enter or on leaving the hex field:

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
