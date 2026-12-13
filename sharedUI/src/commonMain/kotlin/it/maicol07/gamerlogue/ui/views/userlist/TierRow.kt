package it.maicol07.gamerlogue.ui.views.userlist

import it.maicol07.gamerlogue.data.ListTier

/**
 * A tier list on screen: each tier's header followed by its items, then the unranked items under a
 * header of their own. An item's tier is the header above it, so moving a row across a header is
 * what moves a game to another tier.
 */
sealed interface TierRow {
    val key: String

    /** [tier] null for the unranked games. */
    data class Header(val tier: ListTier?) : TierRow {
        override val key: String get() = TierHeaderKeyPrefix + tier?.id.orEmpty()
    }

    data class Item(val id: String) : TierRow {
        override val key: String get() = ItemKeyPrefix + id
    }
}

/** The lazy key prefix of the item rows, telling them apart from the headers and the comments. */
internal const val ItemKeyPrefix = "item-"
private const val TierHeaderKeyPrefix = "tier-"

/** The rows of [itemIds] (in list order) placed by [tierOf]; a tier the list lacks counts as unranked. */
fun tierRows(tiers: List<ListTier>, itemIds: List<String>, tierOf: Map<String, String?>): List<TierRow> {
    val known = tiers.map { it.id }.toSet()
    val byTier = itemIds.groupBy { id -> tierOf[id]?.takeIf { it in known } }
    return buildList {
        (tiers + null).forEach { tier ->
            add(TierRow.Header(tier))
            byTier[tier?.id].orEmpty().forEach { add(TierRow.Item(it)) }
        }
    }
}

/**
 * Moves the item row [fromKey] where [toKey] is. The first tier's header stays on top, so nothing
 * moves above it; a header is never moved. Unchanged rows for any other move.
 */
fun List<TierRow>.moved(fromKey: String, toKey: String): List<TierRow> {
    val from = indexOfFirst { it.key == fromKey }
    val to = indexOfFirst { it.key == toKey }
    if (from < 0 || to < 1 || this[from] !is TierRow.Item) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}

/** The item row [key] moved by [offset] rows, a header counting as one. */
fun List<TierRow>.movedBy(key: String, offset: Int): List<TierRow> {
    val target = getOrNull(indexOfFirst { it.key == key } + offset) ?: return this
    return moved(key, target.key)
}

/** Each item id in row order, with the tier id of the header above it. */
fun List<TierRow>.assignment(): List<Pair<String, String?>> {
    var tier: String? = null
    return mapNotNull { row ->
        when (row) {
            is TierRow.Header -> {
                tier = row.tier?.id
                null
            }
            is TierRow.Item -> row.id to tier
        }
    }
}
