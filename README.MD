<p align="center">
  <img src="assets/logo/kswatch-social-preview.svg" alt="KSwatch logo, a K symbol made of colored swatches, next to the tagline &quot;Color pickers for Compose Multiplatform&quot; and a ring of color swatches" width="100%">
</p>

# KSwatch

KSwatch started as a fork of [Color-Picker-KMP](https://github.com/MohammedAlaaMorsi/Color-Picker-KMP), which was inspired by [compose-color-picker](https://github.com/mhssn95/compose-color-picker).

![colorPickers](assets/colorPickers.png)

![colorPickersDark](assets/colorPickersDark.png)

Color pickers for Compose Multiplatform: classic, circle, ring and simple ring pickers, a dialog and a bottom sheet
container, palettes and recent colors, on Android, JVM (desktop), iOS, macOS, JS and Wasm JS.

- Documentation: https://mihraiz.github.io/KSwatch/
- Live demo: https://mihraiz.github.io/KSwatch/demo/
- API reference: https://mihraiz.github.io/KSwatch/api/

# Download

Publishing to Maven Central is coming soon; until then the coordinates below are the planned ones. Add them to the
`commonMain` dependencies of a multiplatform module, or to the dependencies of a single-platform module:

```kotlin
implementation("io.github.mihraiz:kswatch:1.0.0")

// optional: DataStore backed recent colors
implementation("io.github.mihraiz:kswatch-datastore:1.0.0")
```

Targets and requirements are in [Getting started](https://mihraiz.github.io/KSwatch/getting-started/), and DataStore setup
in [Recent colors](https://mihraiz.github.io/KSwatch/recent-colors/#persistence). On JS and Wasm JS, a DataStore created with
`PreferenceDataStoreFactory.createWithPath` keeps its data in the browser's sessionStorage, keyed by the file name of
the path, so recent colors last only for the tab session.

# Quick start

```kotlin
val state = rememberColorPickerState(Color.Red)
ClassicColorPicker(state = state)
Box(Modifier.size(48.dp).background(state.color))
```

`state` holds the current color and is the single source of truth. Reading `state.color` in composition subscribes to
changes; the pickers themselves read it only while drawing, so dragging does not recompose them.

The [documentation](https://mihraiz.github.io/KSwatch/) covers the four pickers, styling, recent colors, containers,
accessibility, localization and migration from Color-Picker-KMP.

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
