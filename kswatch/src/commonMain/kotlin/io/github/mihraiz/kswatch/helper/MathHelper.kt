package io.github.mihraiz.kswatch.helper

import kotlin.math.PI

internal object MathHelper {
    fun toRadians(degrees: Double): Double {
        return degrees * (PI / 180)
    }
}
