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
| `classicStyle` | `pickerSize` | 200 dp | Preferred size of the square color area (see [Sizing](styling.md#sizing)). |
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
| | `hexTextStyle` | `MaterialTheme.typography.bodyMedium` in a monospace font | Font of the hex code. A color in it wins over the text colors of `hexFieldStyle`. |
| | `hexField` | `hexFieldStyle()` | Style of the hex code field in the preview row. |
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
| `hexFieldStyle` | `shape` | `OutlinedTextFieldDefaults.shape` | Shape of the outline. |
| | `colors` | `OutlinedTextFieldDefaults.colors()` | Colors of the outline, background, text, label, placeholder, `#`, message and cursor, each per state. |

The simple ring has no bars and no round selector, so its style has no `selectorColor` and no `slideBar`. All four style
types implement the sealed interface `ColorPickerStyle`, which exposes the shared attributes `swatchRow`,
`hexTextStyle` and `hexField`.

## Hex field

The [hex field](pickers.md#hex-field) is a Material 3 `OutlinedTextField`. Its font comes from `hexTextStyle`, its shape and colors
from `hexField`:

```kotlin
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
```

For anything more, such as a different kind of text field, see [Your own hex field](pickers.md#your-own-hex-field).

## Sizing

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
preview swatch and text keep their size. The hex field takes the width next to the preview swatch.
