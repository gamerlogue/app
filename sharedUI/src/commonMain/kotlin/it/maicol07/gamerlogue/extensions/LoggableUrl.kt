package it.maicol07.gamerlogue.extensions

/** The URL without its query and fragment, where a sign-in leaves its codes and tokens: the only form to log. */
fun String.loggableUrl(): String = substringBefore('?').substringBefore('#')
