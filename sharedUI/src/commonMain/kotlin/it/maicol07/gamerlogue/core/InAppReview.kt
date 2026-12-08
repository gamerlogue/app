package it.maicol07.gamerlogue.core

import androidx.compose.runtime.Composable

/**
 * Asks the store for a rating of the app, or null where the build has no in-app review (only Play installs do).
 * The store decides whether the prompt shows at all, so the call returns the same either way.
 */
@Composable
expect fun rememberInAppReview(): (suspend () -> Unit)?
