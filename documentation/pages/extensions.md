# Extensions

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
