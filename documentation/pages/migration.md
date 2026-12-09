# Migration from Color-Picker-KMP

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
