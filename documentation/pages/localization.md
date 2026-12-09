# Localization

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
