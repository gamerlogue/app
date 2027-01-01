package it.maicol07.gamerlogue.core

import androidx.compose.ui.text.intl.Locale
import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.coroutines.getBooleanOrNullStateFlow
import com.russhwolf.settings.coroutines.getIntOrNullStateFlow
import com.russhwolf.settings.coroutines.getStringOrNullStateFlow
import it.maicol07.gamerlogue.applyAppLanguage
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.ReviewAspect
import it.maicol07.gamerlogue.isAndroidEmulator
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.ai.AiEngine
import it.maicol07.gamerlogue.services.ai.CloudProvider
import it.maicol07.gamerlogue.services.ai.TranslationLanguage
import it.maicol07.gamerlogue.services.settingsKey
import it.maicol07.gamerlogue.supportedWindowBackdrops
import it.maicol07.gamerlogue.ui.components.RatingScale
import it.maicol07.gamerlogue.ui.components.ReviewMode
import it.maicol07.gamerlogue.ui.components.layout.ContentWidth
import it.maicol07.gamerlogue.ui.components.layout.WindowBackdrop
import it.maicol07.gamerlogue.ui.theme.AppTheme
import it.maicol07.gamerlogue.ui.views.settings.utils.SettingsKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single

/**
 * The single place that knows how user preferences are stored.
 *
 * Both the theme layer and the settings screens read from here, so the key names and the meaning of
 * an absent value (system default) live in one file instead of being re-derived at every call site.
 *
 * App-scoped rather than tied to a screen: [AppTheme] is applied above the navigation host, which
 * has no ViewModel store of its own.
 */
// One getter and one setter per preference: splitting the class would only scatter the key names.
@OptIn(ExperimentalSettingsApi::class)
@Single
@Suppress("TooManyFunctions")
class AppPreferences(private val settings: ObservableSettings) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val theme: StateFlow<AppTheme> =
        settings.getBooleanOrNullStateFlow(scope, SettingsKeys.IS_DARK_THEME.name)
            .mapState(AppTheme::of)

    val useDynamicColors: StateFlow<Boolean> =
        settings.getBooleanOrNullStateFlow(scope, SettingsKeys.USE_DYNAMIC_COLORS.name)
            .mapState { it ?: true }

    val language: StateFlow<String?> =
        settings.getStringOrNullStateFlow(scope, SettingsKeys.LANGUAGE.name)

    /** The Gamerlogue instance every backend call goes to. Read per request, so a change applies at once. */
    val serverUrl: StateFlow<String> =
        settings.getStringOrNullStateFlow(scope, SettingsKeys.SERVER_URL.name)
            .mapState { it ?: DEFAULT_SERVER_URL }

    /** The IGDB endpoint override, or null when it follows [serverUrl]. */
    val igdbApiUrlOverride: StateFlow<String?> =
        settings.getStringOrNullStateFlow(scope, SettingsKeys.IGDB_API_URL.name)

    val ratingScale: StateFlow<RatingScale> =
        settings.getStringOrNullStateFlow(scope, SettingsKeys.RATING_SCALE.name)
            .mapState { name -> RatingScale.entries.find { it.name == name } ?: RatingScale.TEN }

    /** How far a page's content spreads on a wide window; see [ContentWidth]. */
    val contentWidth: StateFlow<ContentWidth> =
        settings.getStringOrNullStateFlow(scope, SettingsKeys.CONTENT_WIDTH.name)
            .mapState { name -> ContentWidth.entries.find { it.name == name } ?: ContentWidth.FIXED }

    /** The desktop window's material. A value from another system, restored by a backup, counts as none. */
    val windowBackdrop: StateFlow<WindowBackdrop> =
        settings.getStringOrNullStateFlow(scope, SettingsKeys.WINDOW_BACKDROP.name)
            .mapState { name ->
                supportedWindowBackdrops.find { it.name == name } ?: WindowBackdrop.NONE
            }

    /** Whether [windowBackdrop] shows behind the pages too, not only the title bar and the navigation. */
    val windowBackdropBehindPages: StateFlow<Boolean> =
        settings.getBooleanOrNullStateFlow(scope, SettingsKeys.WINDOW_BACKDROP_BEHIND_PAGES.name)
            .mapState { it ?: false }

    val reviewMode: StateFlow<ReviewMode> =
        settings.getStringOrNullStateFlow(scope, SettingsKeys.REVIEW_MODE.name)
            .mapState { name -> ReviewMode.entries.find { it.name == name } ?: ReviewMode.BASIC }

    /** The weight each predefined section starts with in a new review, stored as `key:weight` pairs. */
    val sectionWeights: StateFlow<Map<ReviewAspect, Int>> =
        settings.getStringOrNullStateFlow(scope, SettingsKeys.SECTION_WEIGHTS.name)
            .mapState { stored ->
                val weights = stored.orEmpty().split(',').mapNotNull { pair ->
                    val (key, weight) = pair.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
                    ReviewAspect.of(key)?.let { aspect -> weight.toIntOrNull()?.let { aspect to it } }
                }.toMap()
                ReviewAspect.entries.associateWith { weights[it] ?: it.defaultWeight }
            }

    /** Whether a new review weighs every section the same; each review can still switch it. */
    val equalSectionWeights: StateFlow<Boolean> =
        settings.getBooleanOrNullStateFlow(scope, SettingsKeys.EQUAL_SECTION_WEIGHTS.name)
            .mapState { it ?: false }

    val checkUpdatesOnStart: StateFlow<Boolean> =
        settings.getBooleanOrNullStateFlow(scope, SettingsKeys.CHECK_UPDATES_ON_START.name)
            .mapState { it ?: true }

    /**
     * Whether updates and the changelog cover pre-releases. On by default: every release published so far is a
     * pre-release, so the stable-only channel would show nothing at all.
     */
    val updatePrereleases: StateFlow<Boolean> =
        settings.getBooleanOrNullStateFlow(scope, SettingsKeys.UPDATE_PRERELEASES.name)
            .mapState { it ?: true }

    /** Whether the settings are shared with the user's other devices, see `AccountSettingsSync`. */
    val shareSettings: StateFlow<Boolean> =
        settings.getBooleanOrNullStateFlow(scope, SettingsKeys.SHARE_SETTINGS.name)
            .mapState { it ?: true }

    /** The status of an owned game an import adds with no play time: [ownedImportStatuses], out of the backlog by default. */
    val ownedImportStatus: StateFlow<GameLibraryStatus> =
        settings.getStringOrNullStateFlow(scope, SettingsKeys.OWNED_IMPORT_STATUS.name)
            .mapState { name -> ownedImportStatuses.find { it.name == name } ?: GameLibraryStatus.OWNED }

    /** How many days after it was last played an owned game an import adds still counts as being played. */
    val recentlyPlayedDays: StateFlow<Int> =
        settings.getIntOrNullStateFlow(scope, SettingsKeys.RECENTLY_PLAYED_DAYS.name)
            .mapState { days -> days?.takeIf { it in recentlyPlayedDayChoices } ?: DEFAULT_RECENTLY_PLAYED_DAYS }

    /** The master switch of everything that uses AI, off until the user turns it on: check it before any such feature. */
    val aiEnabled: StateFlow<Boolean> =
        settings.getBooleanOrNullStateFlow(scope, SettingsKeys.AI_ENABLED.name)
            .mapState { it ?: false }

    /** What answers, on the device or in the cloud, or null when nothing is chosen. */
    val aiEngine: StateFlow<AiEngine?> =
        settings.getStringOrNullStateFlow(scope, SettingsKeys.AI_ENGINE.name)
            .mapState(AiEngine::of)

    /** The model asked for at each online service that has one. */
    val cloudModels: StateFlow<Map<CloudProvider, String>> =
        settings.getStringOrNullStateFlow(scope, SettingsKeys.AI_CLOUD_MODELS.name)
            .mapState { json -> json?.let { Json.decodeFromString<Map<String, String>>(it) }.orEmpty() }
            .mapState { saved -> CloudProvider.entries.mapNotNull { p -> saved[p.name]?.let { p to it } }.toMap() }

    /** The address of the OpenAI-compatible server, or null for OpenAI's own. */
    val openAiBaseUrl: StateFlow<String?> =
        settings.getStringOrNullStateFlow(scope, SettingsKeys.AI_OPENAI_BASE_URL.name)

    /** The language texts are translated into, or null when it follows the app's. */
    val translationLanguage: StateFlow<TranslationLanguage?> =
        settings.getStringOrNullStateFlow(scope, SettingsKeys.TRANSLATION_LANGUAGE.name)
            .mapState(TranslationLanguage::of)

    val igdbApiUrl: StateFlow<String> = combine(serverUrl, igdbApiUrlOverride, ::resolveIgdbApiUrl)
        .stateIn(scope, SharingStarted.Eagerly, resolveIgdbApiUrl(serverUrl.value, igdbApiUrlOverride.value))

    /** Whether the welcome onboarding was finished or skipped; Settings sets it back to show it again. */
    val onboardingDone: StateFlow<Boolean> =
        settings.getBooleanOrNullStateFlow(scope, SettingsKeys.ONBOARDING_DONE.name)
            .mapState { it ?: false }

    init {
        // The stored language has to reach the platform before the first strings are resolved.
        applyAppLanguage(language.value)
        // ponytail: an install that already stored any setting predates the onboarding, so it skips it. One that
        // never stored one (only possible on local/dev builds, which skip the last seen version) sees it once.
        if (!settings.hasKey(SettingsKeys.ONBOARDING_DONE.name) && SettingsKeys.entries.any { settings.hasKey(it.name) }) {
            setOnboardingDone(true)
        }
    }

    fun setOnboardingDone(done: Boolean) = settings.putBoolean(SettingsKeys.ONBOARDING_DONE.name, done)

    fun setTheme(theme: AppTheme) {
        val isDark = theme.isDark
        if (isDark == null) {
            settings.remove(SettingsKeys.IS_DARK_THEME.name)
        } else {
            settings.putBoolean(SettingsKeys.IS_DARK_THEME.name, isDark)
        }
    }

    fun setUseDynamicColors(use: Boolean) {
        settings.putBoolean(SettingsKeys.USE_DYNAMIC_COLORS.name, use)
    }

    fun setLanguage(language: Locale?) {
        if (language == null) {
            settings.remove(SettingsKeys.LANGUAGE.name)
        } else {
            settings.putString(SettingsKeys.LANGUAGE.name, language.language)
        }
        applyAppLanguage(language?.language)
    }

    fun setCheckUpdatesOnStart(check: Boolean) = settings.putBoolean(SettingsKeys.CHECK_UPDATES_ON_START.name, check)

    fun setUpdatePrereleases(include: Boolean) = settings.putBoolean(SettingsKeys.UPDATE_PRERELEASES.name, include)

    fun setRatingScale(scale: RatingScale) = settings.putString(SettingsKeys.RATING_SCALE.name, scale.name)

    fun setReviewMode(mode: ReviewMode) = settings.putString(SettingsKeys.REVIEW_MODE.name, mode.name)

    fun setSectionWeight(aspect: ReviewAspect, weight: Int) = settings.putString(
        SettingsKeys.SECTION_WEIGHTS.name,
        (sectionWeights.value + (aspect to weight)).entries.joinToString(",") { "${it.key.key}:${it.value}" }
    )

    fun setEqualSectionWeights(equal: Boolean) = settings.putBoolean(SettingsKeys.EQUAL_SECTION_WEIGHTS.name, equal)

    fun setContentWidth(width: ContentWidth) = settings.putString(SettingsKeys.CONTENT_WIDTH.name, width.name)

    fun setWindowBackdrop(backdrop: WindowBackdrop) =
        settings.putString(SettingsKeys.WINDOW_BACKDROP.name, backdrop.name)

    fun setWindowBackdropBehindPages(behindPages: Boolean) =
        settings.putBoolean(SettingsKeys.WINDOW_BACKDROP_BEHIND_PAGES.name, behindPages)

    fun setShareSettings(share: Boolean) = settings.putBoolean(SettingsKeys.SHARE_SETTINGS.name, share)

    fun setOwnedImportStatus(status: GameLibraryStatus) = settings.putString(SettingsKeys.OWNED_IMPORT_STATUS.name, status.name)

    fun setRecentlyPlayedDays(days: Int) = settings.putInt(SettingsKeys.RECENTLY_PLAYED_DAYS.name, days)

    fun setAiEnabled(enabled: Boolean) = settings.putBoolean(SettingsKeys.AI_ENABLED.name, enabled)

    fun setAiEngine(engine: AiEngine?) = putOrRemove(SettingsKeys.AI_ENGINE, engine?.name)

    fun setCloudModel(provider: CloudProvider, model: String?) {
        val models = if (model == null) cloudModels.value - provider else cloudModels.value + (provider to model)
        settings.putString(SettingsKeys.AI_CLOUD_MODELS.name, Json.encodeToString(models.mapKeys { it.key.name }))
    }

    /** Null restores OpenAI's own server. */
    fun setOpenAiBaseUrl(url: String?) = putOrRemove(SettingsKeys.AI_OPENAI_BASE_URL, url)

    /** Null follows the app's language again. */
    fun setTranslationLanguage(language: TranslationLanguage?) = putOrRemove(SettingsKeys.TRANSLATION_LANGUAGE, language?.code)

    /** Null restores [DEFAULT_SERVER_URL]. */
    fun setServerUrl(url: String?) = putOrRemove(SettingsKeys.SERVER_URL, url)

    /** Null makes IGDB follow [serverUrl] again. */
    fun setIgdbApiUrlOverride(url: String?) = putOrRemove(SettingsKeys.IGDB_API_URL, url)

    /** The calendar's last "only my backlog" choice, restored when it opens again. */
    var calendarBacklogOnly: Boolean
        get() = settings.getBoolean(SettingsKeys.CALENDAR_BACKLOG_ONLY.name, false)
        set(value) = settings.putBoolean(SettingsKeys.CALENDAR_BACKLOG_ONLY.name, value)

    /** Whether the game filters open in the advanced view, the last one chosen. */
    var advancedFilters: Boolean
        get() = settings.getBoolean(SettingsKeys.ADVANCED_FILTERS.name, false)
        set(value) = settings.putBoolean(SettingsKeys.ADVANCED_FILTERS.name, value)

    /** The width in dp the user gave the filter panel on this device; 0 until then. */
    var filterPanelWidth: Int
        get() = settings.getInt(SettingsKeys.FILTER_PANEL_WIDTH.name, 0)
        set(value) = settings.putInt(SettingsKeys.FILTER_PANEL_WIDTH.name, value)

    /** IGDB platforms used in past wishlist pushes, most preferred first: preselected for games without one. */
    var wishlistPlatforms: List<Int>
        get() = settings.getString(SettingsKeys.WISHLIST_PLATFORMS.name, "").split(',').mapNotNull(String::toIntOrNull)
        set(value) = settings.putString(SettingsKeys.WISHLIST_PLATFORMS.name, value.joinToString(","))

    /** The IGDB platform the games imported from [service] go on when they release there; null = all of the store's. */
    fun importPlatform(service: ExternalService): Int? = settings.getIntOrNull(service.settingsKey(IMPORT_PLATFORM_KEY))

    fun setImportPlatform(service: ExternalService, platform: Int?) {
        val key = service.settingsKey(IMPORT_PLATFORM_KEY)
        if (platform == null) settings.remove(key) else settings.putInt(key, platform)
    }

    /** The game page's last-picked time-to-beat source (its name), shown first whenever the game has its times. */
    var timeToBeatSource: String?
        get() = settings.getStringOrNull(SettingsKeys.TIME_TO_BEAT_SOURCE.name)
        set(value) = putOrRemove(SettingsKeys.TIME_TO_BEAT_SOURCE, value)

    /** The app version whose news the user has seen; null before the first launch that stored it. */
    var lastSeenVersion: String?
        get() = settings.getStringOrNull(SettingsKeys.LAST_SEEN_VERSION.name)
        set(value) = putOrRemove(SettingsKeys.LAST_SEEN_VERSION, value)

    /** The last year whose Wrapped the app offered; null before the first offer. */
    var lastWrappedYear: Int?
        get() = settings.getIntOrNull(SettingsKeys.LAST_WRAPPED_YEAR.name)
        set(value) {
            val key = SettingsKeys.LAST_WRAPPED_YEAR.name
            if (value == null) settings.remove(key) else settings.putInt(key, value)
        }

    /** Whether the web app's invite to install the app was closed, so it no longer shows at startup. */
    var installPromptDismissed: Boolean
        get() = settings.getBoolean(SettingsKeys.INSTALL_PROMPT_DISMISSED.name, false)
        set(value) = settings.putBoolean(SettingsKeys.INSTALL_PROMPT_DISMISSED.name, value)

    private fun putOrRemove(key: SettingsKeys, value: String?) =
        if (value == null) settings.remove(key.name) else settings.putString(key.name, value)

    private fun <T, R> StateFlow<T>.mapState(transform: (T) -> R): StateFlow<R> =
        map(transform).stateIn(scope, SharingStarted.Eagerly, transform(value))
}

/** The choices of [AppPreferences.ownedImportStatus]. */
val ownedImportStatuses = listOf(GameLibraryStatus.OWNED, GameLibraryStatus.BACKLOG)

/** The choices of [AppPreferences.recentlyPlayedDays]. */
val recentlyPlayedDayChoices = listOf(7, 14, 30, 90)

private const val DEFAULT_RECENTLY_PLAYED_DAYS = 30

const val OFFICIAL_SERVER_URL = "https://gamerlogue.maicol07.it"

/** Settings key suffix of a service's [AppPreferences.importPlatform]. */
internal const val IMPORT_PLATFORM_KEY = "importPlatform"

/** The host machine as seen from an Android emulator, where a local backend is usually running. */
private const val EMULATOR_SERVER_URL = "http://10.0.2.2"

val DEFAULT_SERVER_URL = if (isAndroidEmulator) EMULATOR_SERVER_URL else OFFICIAL_SERVER_URL

/** The backend proxies IGDB, so by default its endpoint lives under the server. */
fun igdbApiUrlFor(serverUrl: String) = "$serverUrl/api/igdb"

private fun resolveIgdbApiUrl(serverUrl: String, override: String?) = override ?: igdbApiUrlFor(serverUrl)
