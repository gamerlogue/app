package it.maicol07.gamerlogue.services

import at.released.igdbclient.model.Game
import it.maicol07.gamerlogue.extensions.igdb.platformNames

/** A platform name as it compares across catalogs: case, spaces and punctuation dropped. */
private fun platformKey(name: String): String = name.lowercase().filter { it.isLetterOrDigit() }

/**
 * The IGDB platform ids [ref] gives for [game]: the ids the service states outright (kept only where [game]
 * releases on them, since another one comes from a wrong match), else its own platform names matched against
 * the game's IGDB platforms by name or abbreviation, ignoring case and punctuation. A name matching none of
 * the game's platforms, or several, is dropped rather than guessed.
 */
fun resolvePlatformIds(ref: ExternalGameRef, game: Game): List<Int> {
    val byId = game.platformNames
    if (ref.platformIds.isNotEmpty()) return ref.platformIds.filter { it in byId }
    return ref.platformNames.mapNotNull { name ->
        val key = platformKey(name)
        byId.entries.singleOrNull { (_, names) -> names.any { platformKey(it) == key } }?.key
    }.distinct()
}
