package it.maicol07.gamerlogue.services

import at.released.igdbclient.model.Game
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.data.MAX_RATING

/** One thing an import changes on an entry already in the library, for the preview to show. */
sealed interface EntryChange {
    /** Whether the import saves the game itself for this change, rather than its metadata or review alone. */
    val savesEntry: Boolean get() = false

    /** The game becomes owned on [service]; [before] = the services it was owned on, null when it wasn't owned. */
    data class Owned(val before: List<String>?, val service: ExternalService) : EntryChange {
        override val savesEntry get() = true
    }

    data class Edition(val name: String) : EntryChange {
        override val savesEntry get() = true
    }

    /** The platforms added to the ones the game is owned on. */
    data class OwnedPlatforms(val before: List<Int>, val added: List<Int>) : EntryChange
    data class Platforms(val ids: List<Int>) : EntryChange
    data class PlayedTime(val before: Int?, val after: Int) : EntryChange
    data class Completion(val after: CompletionStatus) : EntryChange
    data class StartDate(val after: String) : EntryChange
    data class EndDate(val after: String) : EntryChange
    data class AddedAt(val before: String?, val after: String) : EntryChange
    data class Rating(val after: Int) : EntryChange
    data class Review(val after: String) : EntryChange
}

/**
 * What importing [ref], matched to [game], from [connector] on [platforms] changes on its [entry], following the rules of the imports
 * themselves ([LibrarySync.importOwned] when [asOwned], [metadataImports], [reviewImports]). Empty when the entry is
 * up to date. The service's last-change date is left out: it is bookkeeping, not worth reviewing a game for.
 */
internal fun entryChanges(
    entry: LibraryEntry,
    game: Game,
    ref: ExternalGameRef,
    connector: ServiceConnector,
    asOwned: Boolean,
    platforms: List<Int>,
): List<EntryChange> {
    val saved = savedChanges(entry, game, connector, asOwned)
    // The store's platforms are only written when the game itself is saved.
    val storePlatforms = if (saved.isEmpty()) emptyList() else platforms
    return saved + platformChanges(entry, storePlatforms, asOwned) + metadataChanges(entry, game, ref, storePlatforms) +
        reviewChanges(entry, ref)
}

/** The changes that save the game itself ([EntryChange.savesEntry]). */
private fun savedChanges(
    entry: LibraryEntry,
    game: Game,
    connector: ServiceConnector,
    asOwned: Boolean,
): List<EntryChange> = buildList {
    if (asOwned && (!entry.owned || connector.service.name !in entry.ownedOn)) {
        add(EntryChange.Owned(entry.ownedOn.takeIf { entry.owned }, connector.service))
    }
    // The list attributes throw on an entry that never had them set.
    val editions = runCatching { entry.editionsIds }.getOrDefault(emptyList())
    if (game.version_parent != null && game.id.toInt() !in editions) add(EntryChange.Edition(game.name))
}

private fun platformChanges(entry: LibraryEntry, storePlatforms: List<Int>, asOwned: Boolean): List<EntryChange> {
    val added = if (asOwned) storePlatforms - entry.ownedPlatformsIds.toSet() else emptyList()
    return if (added.isEmpty()) emptyList() else listOf(EntryChange.OwnedPlatforms(entry.ownedPlatformsIds, added))
}

/** What [metadataImports] adds; [storePlatforms], saved before it, take the place of the ref's platforms. */
private fun metadataChanges(
    entry: LibraryEntry,
    game: Game,
    ref: ExternalGameRef,
    storePlatforms: List<Int>,
): List<EntryChange> {
    val entries = listOf(entry)
    val refs = mapOf(entry.gameId to ref)
    val metadata = metadataImports(entries, refs, mapOf(entry.gameId to game), completionImports(entries, refs))[entry.gameId]
        ?: EntryMetadata()
    val hasPlatforms = runCatching { entry.platformsIds.isNotEmpty() }.getOrDefault(false)
    val platforms = if (hasPlatforms) emptyList() else storePlatforms.ifEmpty { metadata.platformIds }
    return listOfNotNull(
        platforms.takeIf { it.isNotEmpty() }?.let { EntryChange.Platforms(it) },
        metadata.playedMinutes?.let { EntryChange.PlayedTime(entry.playedTime, it) },
        metadata.completion?.let { EntryChange.Completion(it) },
        metadata.startDate?.let { EntryChange.StartDate(it) },
        metadata.endDate?.let { EntryChange.EndDate(it) },
        metadata.addedAt?.let { EntryChange.AddedAt(entry.addedAt, it) },
    )
}

private fun reviewChanges(entry: LibraryEntry, ref: ExternalGameRef): List<EntryChange> =
    if (reviewImports(listOf(entry), mapOf(entry.gameId to ref)).isEmpty()) {
        emptyList()
    } else {
        listOfNotNull(
            ref.rating?.takeIf { it in 0..MAX_RATING }?.let { EntryChange.Rating(it) },
            ref.review?.takeIf { it.isNotBlank() }?.let { EntryChange.Review(it) },
        )
    }
