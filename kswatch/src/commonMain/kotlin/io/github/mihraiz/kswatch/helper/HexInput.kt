package io.github.mihraiz.kswatch.helper

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.maxTextLength
import io.github.mihraiz.kswatch.ext.alpha

/** Digits of a code with alpha, the longest code there is. */
internal const val MaxHexDigits = 8

/**
 * The color of a complete hex code, or null. Accepts RRGGBB and AARRGGBB in either case, digits
 * only. A six-digit code takes its alpha from [current].
 */
internal fun parseHexColor(digits: String, current: Color): Color? {
    if (!digits.all(Char::isHexDigit)) return null
    return when (digits.length) {
        6 -> Color((current.alpha() shl 24) or digits.toInt(16))
        MaxHexDigits -> Color(digits.toLong(16))
        else -> null
    }
}

/**
 * Drops every character that is not a hex digit, a # included. An edit that still leads to more
 * than [MaxHexDigits] digits is rejected as a whole.
 */
internal object HexInputTransformation : InputTransformation {
    override fun SemanticsPropertyReceiver.applySemantics() {
        maxTextLength = MaxHexDigits
    }

    override fun TextFieldBuffer.transformInput() {
        for (index in length - 1 downTo 0) {
            if (!charAt(index).isHexDigit()) replace(index, index + 1, "")
        }
        if (length > MaxHexDigits) revertAllChanges()
    }
}

private fun Char.isHexDigit(): Boolean = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'
