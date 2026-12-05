package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.runtime.Composable
import at.released.igdbclient.model.Collection
import at.released.igdbclient.model.Company
import at.released.igdbclient.model.GameEngine
import at.released.igdbclient.model.IgdbImageSize
import at.released.igdbclient.util.igdbImageUrl
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.gamelist__company_founded
import gamerlogue.sharedui.generated.resources.gamelist__company_parent
import it.maicol07.gamerlogue.extensions.countryNameOf
import it.maicol07.gamerlogue.extensions.igdb.localizedName
import it.maicol07.gamerlogue.ui.components.HeaderLink
import it.maicol07.gamerlogue.ui.components.ListHeader
import it.maicol07.gamerlogue.ui.views.game.components.websiteInfo
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** A developer's or publisher's logo, founding year, country, parent company, description and websites. */
@Composable
internal fun CompanyHeader(company: Company) = ListHeader(
    title = company.name,
    subtitle = listOfNotNull(
        company.start_date?.let {
            val year = Instant.fromEpochSeconds(it.getEpochSecond()).toLocalDateTime(TimeZone.UTC).year
            stringResource(Res.string.gamelist__company_founded, year)
        },
        countryNameOf(company.country),
        company.parent?.name?.takeIf(String::isNotBlank)?.let { stringResource(Res.string.gamelist__company_parent, it) },
    ).joinToString(" · "),
    description = company.description,
    logoUrl = company.logo?.let { igdbImageUrl(it.image_id, IgdbImageSize.LOGO_MEDIUM) },
    links = company.websites.map { it.url }.filter(String::isNotBlank).map { url ->
        websiteInfo(url).let { HeaderLink(url, it.label, it.icon) }
    },
)

/** A game engine's logo, the companies behind it and its description. */
@Composable
internal fun EngineHeader(engine: GameEngine) = ListHeader(
    title = engine.name,
    subtitle = engine.companies.map { it.name }.filter(String::isNotBlank).joinToString(),
    description = engine.description,
    logoUrl = engine.logo?.let { igdbImageUrl(it.image_id, IgdbImageSize.LOGO_MEDIUM) },
    links = emptyList(),
)

/** A series' name and type; IGDB has nothing else on collections. */
@Composable
internal fun CollectionHeader(collection: Collection) = ListHeader(
    title = collection.name,
    subtitle = collection.type?.localizedName,
    description = "",
    logoUrl = null,
    links = emptyList(),
)
