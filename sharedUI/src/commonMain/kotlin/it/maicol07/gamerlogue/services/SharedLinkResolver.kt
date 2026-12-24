package it.maicol07.gamerlogue.services

import androidx.navigation3.runtime.NavKey
import io.ktor.http.parseUrl
import it.maicol07.gamerlogue.core.APP_LINK_HOST
import it.maicol07.gamerlogue.core.appLinkDestination
import it.maicol07.gamerlogue.extensions.igdb.detailNavKey
import org.koin.core.annotation.Single

private val urlInText = Regex("https?://\\S+")

/**
 * The game a link shared to the app names: one of the app's own links, or a store page IGDB maps to a game.
 * Only an exact match counts: a shared link has no name to guess from, and a wrong game is worse than none.
 */
@Single
class SharedLinkResolver(
    private val connectors: Map<ExternalService, ServiceConnector>,
    private val matcher: GameMatcher,
) {
    /** The destination of the first link in [text], or null when it names no game this app can find. */
    suspend fun resolve(text: String): NavKey? {
        val url = parseUrl(urlInText.find(text)?.value ?: return null) ?: return null
        if (url.host == APP_LINK_HOST) return appLinkDestination(url.encodedPathAndQuery, url.encodedFragment)
        val connector = connectorFor(url.host) ?: return null
        val uid = connector.uidFromUrl(url.toString()) ?: return null
        return matcher.match(connector, listOf(ExternalGameRef(uid)))
            // A bundle has no page of its own here, and any one of its games would be the wrong answer.
            .firstOrNull { it.confident && it.ref.bundleUid == null }
            ?.game
            ?.detailNavKey
    }

    // By host first: the connectors' uid patterns are written for their own store's URLs, and some (Xbox's 12-char
    // product id) would read an id out of any other site's path.
    private fun connectorFor(host: String): ServiceConnector? {
        val bare = host.removePrefix("www.")
        return connectors.values.firstOrNull {
            val own = it.host.removePrefix("www.")
            bare == own || bare.endsWith(".$own")
        }
    }
}
