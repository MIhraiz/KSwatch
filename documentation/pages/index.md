# KSwatch

![KSwatch logo, a K symbol made of colored swatches, next to the tagline "Color pickers for Compose Multiplatform" and a ring of color swatches](assets/logo/kswatch-social-preview.svg)

KSwatch is a color picker library for Compose Multiplatform. It runs on Android, JVM (desktop), iOS, macOS, JS and Wasm JS.

KSwatch started as a fork of [Color-Picker-KMP](https://github.com/MohammedAlaaMorsi/Color-Picker-KMP), which was inspired by [compose-color-picker](https://github.com/mhssn95/compose-color-picker).

![colorPickers](assets/colorPickers.png)

![colorPickersDark](assets/colorPickersDark.png)

```kotlin
val state = rememberColorPickerState(Color.Red)
ClassicColorPicker(state = state)
Box(Modifier.size(48.dp).background(state.color))
```

## What's in the guide

- [Getting started](getting-started.md): the Maven coordinates, requirements and a first picker.
- [Pickers](pickers.md): the classic, circle, ring and simple ring pickers, and their state.
- [Styling](styling.md): styles, their defaults, and sizing.
- [Recent colors](recent-colors.md): the palette, recent colors, and keeping them in a DataStore.
- [Containers](containers.md): showing a picker in a dialog or a modal bottom sheet.
- [Accessibility and keyboard](accessibility.md): screen readers, focus and keys.
- [Localization](localization.md): on-screen texts and accessibility labels.
- [Extensions](extensions.md): `Color.toHex()` and `Modifier.transparentBackground`.
- [Running the sample](sample.md): the sample app on desktop, Android, iOS and the web.
- [Migration from Color-Picker-KMP](migration.md): breaking changes and how to move code over.
- [License](license.md)

Try the pickers in the [live demo](https://mihraiz.github.io/KSwatch/demo/), or browse the
[API reference](https://mihraiz.github.io/KSwatch/api/).
