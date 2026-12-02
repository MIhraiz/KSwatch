package io.github.mihraiz.kswatch.helper

import androidx.compose.runtime.staticCompositionLocalOf

/** Test seam: reports every execution of an instrumented composable body or cache build. Null in production. */
internal val LocalRecompositionProbe = staticCompositionLocalOf<((scope: String) -> Unit)?> { null }
