package io.github.mihraiz.kswatch

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.text.AnnotatedString
import io.github.mihraiz.kswatch.ext.argb
import io.github.mihraiz.kswatch.ext.toHex
import kotlin.math.abs
import kotlin.test.assertTrue

internal fun SemanticsNodeInteraction.pixels(): PixelMap = captureToImage().toPixelMap()

internal fun assertColorNear(expected: Color, actual: Color, tolerance: Int = 2, message: String = "") {
    val e = expected.argb()
    val a = actual.argb()
    assertTrue(
        e.indices.all { abs(e[it] - a[it]) <= tolerance },
        "$message expected #${expected.toHex()} was #${actual.toHex()}"
    )
}

internal fun PixelMap.assertPixel(x: Float, y: Float, expected: Color, tolerance: Int = 8) =
    assertColorNear(expected, this[x.toInt(), y.toInt()], tolerance, "pixel ($x, $y)")

internal fun PixelMap.pixelIs(x: Float, y: Float, color: Color, tolerance: Int = 8): Boolean {
    val e = color.argb()
    val a = this[x.toInt(), y.toInt()].argb()
    return e.indices.all { abs(e[it] - a[it]) <= tolerance }
}

/** Ends exactly at [to]. Picking follows from the press and every move. */
internal fun TouchInjectionScope.dragTo(from: Offset, to: Offset, steps: Int = 8) {
    down(from)
    for (i in 1..steps) moveTo(lerp(from, to, i / steps.toFloat()))
    up()
}

/** True when the thumb of a slide bar at [progress] is drawn in [color], on the bar pixel map. */
internal fun PixelMap.hasBarThumbAt(progress: Float, color: Color = Color.Magenta): Boolean {
    val h = height.toFloat()
    return pixelIs(h / 2 + (width - h) * progress, h / 2, color)
}

/** The field shows the fixed prefix and exactly these editable digits. */
internal fun SemanticsNodeInteraction.assertHexDigits(digits: String): SemanticsNodeInteraction =
    assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(digits)))
        .assertTextContains("#")
