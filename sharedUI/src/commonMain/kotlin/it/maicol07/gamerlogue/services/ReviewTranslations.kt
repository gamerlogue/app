package it.maicol07.gamerlogue.services

import com.russhwolf.settings.ObservableSettings
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.services.ai.TranslationLanguage
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import org.koin.core.annotation.Single

/** The [translation] the user approved for a review, good only while its text is still [original]. */
@Serializable
data class ApprovedTranslation(val original: String, val translation: String)

/** A review's [text] with no approved translation in the [language] that [services] want it in. */
data class PendingTranslation(val gameId: Int, val language: TranslationLanguage, val text: String, val services: List<ExternalService>)

/**
 * The language each service gets the user's reviews in, and the translations the user approved. The review sync sends
 * nothing else to a service with a language: a review waits there until its translation is approved.
 */
@Single
class ReviewTranslations(private val settings: ObservableSettings, storage: SyncStorage) {
    /** By language code, then IGDB id. */
    private val store = storage.dataStore(
        name = "review-translations",
        serializer = MapSerializer(String.serializer(), MapSerializer(Int.serializer(), ApprovedTranslation.serializer())),
        default = emptyMap(),
    )

    /** Null: reviews go as they are written. */
    fun language(service: ExternalService): TranslationLanguage? =
        TranslationLanguage.of(settings.getStringOrNull(service.settingsKey(LANGUAGE_KEY)))

    fun setLanguage(service: ExternalService, language: TranslationLanguage?) {
        val key = service.settingsKey(LANGUAGE_KEY)
        if (language == null) settings.remove(key) else settings.putString(key, language.code)
    }

    suspend fun approve(gameId: Int, language: TranslationLanguage, approved: ApprovedTranslation) {
        store.updateData { it + (language.code to it[language.code].orEmpty() + (gameId to approved)) }
    }

    /** The approved translation of [text], the review of [gameId] as it is now. */
    @Suppress("RedundantSuspendModifier") // False positive: detekt has no serialization plugin, `data` resolves wrong.
    suspend fun approved(gameId: Int, language: TranslationLanguage, text: String): String? =
        store.data.first()[language.code]?.get(gameId)?.takeIf { normalizeText(it.original) == normalizeText(text) }?.translation

    /** What the user has yet to approve for the services this device syncs [entry]'s review with. */
    suspend fun pending(entry: LibraryEntry): List<PendingTranslation> {
        val text = localReview(entry).value.text ?: return emptyList()
        return ExternalService.entries
            .filter { isServiceSyncSupported && settings.isOn(it, SyncCoordinator.CONNECTED) && settings.isOn(it, SyncCoordinator.REVIEW_SYNC) }
            .groupBy(::language)
            .mapNotNull { (language, services) -> language?.let { PendingTranslation(entry.gameId, it, text, services) } }
            .filter { approved(it.gameId, it.language, it.text) == null }
    }

    private fun ObservableSettings.isOn(service: ExternalService, key: String) = getBoolean(service.settingsKey(key), false)

    companion object {
        const val LANGUAGE_KEY = "reviewLanguage"
    }
}
