package it.maicol07.gamerlogue.extensions

import kotlin.coroutines.cancellation.CancellationException

/**
 * [runCatching] around a suspending [block]: a cancellation escapes instead of being recorded as a
 * failure, so a cancelled sync is never mistaken for one whose request failed.
 */
inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
    runCatching(block).onFailure { if (it is CancellationException) throw it }
