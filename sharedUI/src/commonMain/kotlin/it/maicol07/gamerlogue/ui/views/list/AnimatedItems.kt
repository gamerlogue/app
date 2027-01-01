package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * [items] one below the other: those added later grow in, and the `remove` given to [item] shrinks it away before
 * calling [onRemove] with its position. The items need no identity of their own.
 */
@Composable
internal fun <T> AnimatedItems(items: List<T>, onRemove: (Int) -> Unit, item: @Composable (index: Int, item: T, remove: () -> Unit) -> Unit) {
    val keys = remember { ItemKeys(items) }
    keys.follow(items)
    val currentOnRemove by rememberUpdatedState(onRemove)
    val motion = MaterialTheme.motionScheme
    Column {
        items.forEachIndexed { index, value ->
            val id = keys.ids[index]
            key(id) {
                val visible = remember { MutableTransitionState(keys.isInitial(id)).apply { targetState = true } }
                LaunchedEffect(visible.isIdle, visible.currentState) {
                    if (visible.isIdle && !visible.currentState) {
                        keys.leaving = id
                        currentOnRemove(keys.ids.indexOf(id))
                    }
                }
                AnimatedVisibility(
                    visibleState = visible,
                    enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                    exit = shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.defaultEffectsSpec()),
                ) {
                    item(index, value) { visible.targetState = false }
                }
            }
        }
    }
}

/** An id for each item of a list, which stays with it while others are added and removed around it. */
internal class ItemKeys(private var items: List<Any?>) {
    private val initialCount = items.size
    private var next = initialCount

    var ids: List<Int> = items.indices.toList()
        private set

    /** The item about to be removed: which one it was cannot be told from the list when it has an equal. */
    var leaving: Int? = null

    fun isInitial(id: Int) = id < initialCount

    fun follow(changed: List<Any?>) {
        if (changed == items) return
        val firstChange = items.zip(changed).indexOfFirst { (before, after) -> before != after }
            .let { if (it < 0) minOf(items.size, changed.size) else it }
        ids = when (changed.size) {
            items.size -> ids
            items.size + 1 -> ids.take(firstChange) + next++ + ids.drop(firstChange)
            items.size - 1 -> ids - (leaving?.takeIf { it in ids } ?: ids[firstChange])
            else -> changed.map { next++ }
        }
        leaving = null
        items = changed
    }
}
