package it.maicol07.gamerlogue.ui

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

/**
 * The text a composable renders for [resource], in the JVM's own locale. UI tests must look nodes up
 * through these and never through an English literal: the test JVM picks up the machine's locale, so
 * a literal passes or fails depending on who runs it.
 */
fun string(resource: StringResource, vararg formatArgs: Any): String = runBlocking {
    if (formatArgs.isEmpty()) getString(resource) else getString(resource, *formatArgs)
}

fun pluralString(resource: PluralStringResource, quantity: Int, vararg formatArgs: Any): String = runBlocking {
    if (formatArgs.isEmpty()) {
        getPluralString(resource, quantity)
    } else {
        getPluralString(resource, quantity, *formatArgs)
    }
}
