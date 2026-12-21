# Accessibility and keyboard

Every picker works with screen readers and a keyboard. Each slide bar and the ring canvas is announced as a slider (name, value,
range) that accessibility services can adjust. The color area of the classic, circle and simple ring pickers is announced with
the selected color as its state and offers four actions that move a big step up and down on each axis. Swatches are buttons
named after their color, and the section labels are headings.

The hex code in the preview row is a Material 3 text field named by its label. One second after the last edit, a text that is
not a complete code marks the field as invalid and the `hexError` label is announced, once. Keys pressed in the field edit its
text and never move the picker. A field of your own in the `hexField` slot needs its own name and error.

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
