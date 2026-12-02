package io.github.mihraiz.kswatch.ext

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.toArgb
import io.github.mihraiz.kswatch.data.Hsv

/**
 * Returns an integer array for all color channels value.
 */
internal fun Color.argb(): IntArray {
    val argb = toArgb()
    val alpha = argb shr 24 and 0xff
    val red = argb shr 16 and 0xff
    val green = argb shr 8 and 0xff
    val blue = argb and 0xff
    return intArrayOf(alpha, red, green, blue)
}

/**
 * Returns the red value as an integer.
 */
internal fun Color.red(): Int {
    return toArgb() shr 16 and 0xff
}

/**
 * Returns the green value as an integer.
 */
internal fun Color.green(): Int {
    return toArgb() shr 8 and 0xff
}

/**
 * Returns the blue value as an integer.
 */
internal fun Color.blue(): Int {
    return toArgb() and 0xff
}

/**
 * Returns the alpha value as an integer.
 */
internal fun Color.alpha(): Int {
    return toArgb() shr 24 and 0xff
}

/**
 * Returns the color as a lower case hex string with two digits per channel, in the order alpha, red, green, blue.
 * @param hexPrefix Add # char before the hex number.
 * @param includeAlpha Include the alpha value within the hex string.
 */
public fun Color.toHex(hexPrefix: Boolean = false, includeAlpha: Boolean = true): String {
    val (alpha, red, green, blue) = argb()
    return buildString {
        if (hexPrefix) {
            append("#")
        }
        if (includeAlpha) {
            append(alpha.toHex())
        }
        append(red.toHex())
        append(green.toHex())
        append(blue.toHex())
    }
}

/**
 * Returns the color in the HSV model, see [Hsv].
 */
internal fun Color.toHsv(): Hsv {
    val srgb = convert(ColorSpaces.Srgb)
    val r = srgb.red
    val g = srgb.green
    val b = srgb.blue

    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min

    val h = when {
        delta == 0f -> 0f
        max == r -> ((g - b) / delta) % 6
        max == g -> ((b - r) / delta) + 2
        else -> ((r - g) / delta) + 4
    } * 60

    return Hsv(
        hue = if (h < 0) h + 360 else h,
        saturation = if (max == 0f) 0f else delta / max,
        value = max,
    )
}

private fun Int.toHex(): String {
    return this.toString(16).let {
        if (it.length == 1) {
            "0$it"
        } else {
            it
        }
    }
}