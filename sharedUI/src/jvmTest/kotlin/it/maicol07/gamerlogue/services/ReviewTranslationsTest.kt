package it.maicol07.gamerlogue.services

import at.released.igdbclient.IgdbClient
import at.released.igdbclient.IgdbEndpoint
import at.released.igdbclient.IgdbResult
import at.released.igdbclient.IgdbWebhookApi
import at.released.igdbclient.apicalypse.ApicalypseQuery
import at.released.igdbclient.error.IgdbHttpErrorResponse
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.GameResult
import com.russhwolf.settings.MapSettings
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.headersOf
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.services.ai.TranslationLanguage
import it.maicol07.gamerlogue.services.connectors.BackloggeryConnector
import it.maicol07.gamerlogue.ui.defaultPreferences
import okio.Buffer
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module

private val Service = ExternalService.BACKLOGGERY
private const val ORIGINAL = "Bel gioco."
private const val TRANSLATION = "Good game."

/** A service with one game reviewed as [review], as its script reads it; every write is confirmed. */
private class ReviewSession(var review: String) : WebSession {
    val writes = mutableListOf<String>()
    override val skips = mutableListOf<SkippedWrite>()
    override val currentUrl: String = "https://backloggery.com/"
    override suspend fun awaitLogin(connector: ServiceConnector) = Unit
    override fun reportProgress(done: Int, total: Int) = Unit
    override fun reportSkip(skip: SkippedWrite) {
        skips += skip
    }

    override suspend fun run(step: WebStep): List<ExternalGameRef> {
        writes += step.script
        return listOf(ExternalGameRef("bg-1", gameId = 1))
    }

    override suspend fun <T> read(source: DataSource<T>, phase: SyncPhase): T = when (source) {
        is DataSource.Web -> source.parse("""[{"uid":"bg-1","gameId":1,"name":"Game 1","review":"$review"}]""")
        is DataSource.Api -> error("No API reads expected")
    }

    override suspend fun confirmPush(games: List<LibrarySync.OutgoingGame>) = games
}

private object OneGameIgdb : IgdbClient {
    override val webhookApi: IgdbWebhookApi get() = error("No webhooks expected")
    override suspend fun <T : Any> execute(
        endpoint: IgdbEndpoint<T>,
        query: ApicalypseQuery,
    ): IgdbResult<T, IgdbHttpErrorResponse> {
        val buffer = Buffer()
        if (endpoint == IgdbEndpoint.GAME) buffer.write(GameResult.ADAPTER.encode(GameResult(games = listOf(Game(id = 1, name = "Game 1")))))
        return IgdbResult.Success(endpoint.resultParser(query, buffer))
    }
}

class ReviewTranslationsTest : StringSpec({
    val settings = MapSettings()
    var review = ORIGINAL
    val client = HttpClient(
        MockEngine {
            respond(
                """{"data":[{"type":"LibraryEntry","id":"1","attributes":{"game_id":1,"status":"PLAYING","review":"$review"}}],
                    "meta":{"totalItems":1}}""",
                headers = headersOf("Content-Type", "application/vnd.api+json"),
            )
        },
    )

    beforeTest {
        settings.clear()
        settings.putBoolean(Service.settingsKey(SyncCoordinator.CONNECTED), true)
        settings.putBoolean(Service.settingsKey(SyncCoordinator.REVIEW_SYNC), true)
        review = ORIGINAL
        startKoin {
            modules(
                module {
                    single(named("JsonApiHttpClient")) { client }
                    single { defaultPreferences() }
                },
            )
        }
    }
    afterTest { stopKoin() }

    /** The runner of a device whose last sync left [ORIGINAL]'s older version on both sides. */
    suspend fun runner(translations: ReviewTranslations): SyncRunner {
        val reporter = ExceptionReporter()
        val matcher = GameMatcher(OneGameIgdb, reporter, MatchMemory(testSyncStorage()))
        val wishlist = WishlistSyncState(testSyncStorage())
        val library = LibrarySync(matcher, reporter, LibraryChanges(), ProfileApi(), wishlist, defaultPreferences())
        val tracker = TrackerSync(testSyncStorage(), matcher, library)
        val reviews = ReviewSyncState(testSyncStorage())
        val old = ReviewValue(null, "Old.")
        reviews.record(Service, mapOf(1 to SyncedReview("bg-1", old, old)))
        val connectors = mapOf<ExternalService, ServiceConnector>(Service to BackloggeryConnector())
        return SyncRunner(connectors, settings, library, tracker, matcher, reviews, translations)
    }

    "a review waits for its translation, which goes in its place and is not read back as a change" {
        val translations = ReviewTranslations(settings, testSyncStorage())
        translations.setLanguage(Service, TranslationLanguage.ENGLISH)
        val runner = runner(translations)
        val session = ReviewSession("Old.")

        runner.syncReviews(Service, session)?.sent.orEmpty().shouldBeEmpty()
        session.writes.shouldBeEmpty()
        session.skips.map { it.reason } shouldBe listOf(SkipReason.TRANSLATION_TO_APPROVE)

        session.skips.clear()
        translations.approve(1, TranslationLanguage.ENGLISH, ApprovedTranslation(ORIGINAL, TRANSLATION))
        runner.syncReviews(Service, session)?.pushed shouldBe 1
        session.writes.single() shouldContain TRANSLATION
        session.writes.single() shouldNotContain ORIGINAL

        session.review = TRANSLATION
        repeat(2) {
            val again = checkNotNull(runner.syncReviews(Service, session))
            again.pulled shouldBe 0
            again.pushed shouldBe 0
            again.conflicts shouldBe 0
        }
        session.writes shouldHaveSize 1
        session.skips.shouldBeEmpty()

        // Edited on the service: asked about, never pulled over the original.
        session.review = "A good game."
        val edited = checkNotNull(runner.syncReviews(Service, session))
        edited.pulled shouldBe 0
        edited.conflicts shouldBe 1
    }

    "with no language the review goes as it is written" {
        val session = ReviewSession("Old.")
        runner(ReviewTranslations(settings, testSyncStorage())).syncReviews(Service, session)?.pushed shouldBe 1
        session.writes.single() shouldContain ORIGINAL
    }

    "a translation is to approve again once the review changes, only for the services synced here" {
        val translations = ReviewTranslations(settings, testSyncStorage())
        val entry = LibraryEntry().apply {
            gameId = 1
            this.review = ORIGINAL
        }
        translations.pending(entry).shouldBeEmpty()
        translations.setLanguage(Service, TranslationLanguage.ENGLISH)
        translations.pending(entry) shouldBe listOf(PendingTranslation(1, TranslationLanguage.ENGLISH, ORIGINAL, listOf(Service)))

        translations.approve(1, TranslationLanguage.ENGLISH, ApprovedTranslation(ORIGINAL, TRANSLATION))
        translations.pending(entry).shouldBeEmpty()
        entry.review = "Brutto gioco."
        translations.pending(entry) shouldHaveSize 1

        // Connected with a review language, even when auto-sync is off (for manual review sync).
        settings.putBoolean(Service.settingsKey(SyncCoordinator.REVIEW_SYNC), false)
        translations.pending(entry) shouldHaveSize 1

        settings.putBoolean(Service.settingsKey(SyncCoordinator.CONNECTED), false)
        translations.pending(entry).shouldBeEmpty()
    }
})
