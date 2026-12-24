package it.maicol07.gamerlogue.services

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Three-way merge of a value two sides may both have changed since [base], null standing for no value. Objects merge
 * entry by entry (an entry is never mixed) and arrays as sets. On a real conflict [local] wins, being the last to
 * reach the other side, unless there is no [base] to tell a change from an old value: then [remote] does.
 */
internal fun mergeJson(base: JsonElement?, local: JsonElement?, remote: JsonElement?): JsonElement? = when {
    local is JsonObject && remote is JsonObject -> {
        val old = base as? JsonObject ?: JsonObject(emptyMap())
        val keys = remote.keys + local.keys
        JsonObject(keys.mapNotNull { key -> mergeEntry(old[key], local[key], remote[key])?.let { key to it } }.toMap())
    }
    local is JsonArray && remote is JsonArray -> {
        val old = (base as? JsonArray).orEmpty().toSet()
        JsonArray((remote - (old - local.toSet()) + (local - old)).distinct())
    }
    else -> mergeEntry(base, local, remote)
}

private fun mergeEntry(base: JsonElement?, local: JsonElement?, remote: JsonElement?): JsonElement? = when {
    local == base -> remote
    remote == base -> local
    base == null -> remote
    else -> local
}
