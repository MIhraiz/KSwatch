package io.github.mihraiz.kswatch.helper

/**
 * Remembers whether typing in the hex field changed the color since the picker's
 * onColorChangeFinished last ran. Shared by a picker and its hex field, because a gesture that
 * finishes after typing reports the typed change too. The picker clears [pending] whenever it runs
 * onColorChangeFinished. Plain state: it is never read in composition.
 */
internal class TypedChange {
    var pending: Boolean = false
}
