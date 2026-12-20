package it.maicol07.gamerlogue.desktop

import androidx.navigation3.runtime.NavKey
import it.maicol07.gamerlogue.core.APP_LINK_HOST
import it.maicol07.gamerlogue.core.appLinkDestination
import java.net.URI

private const val CUSTOM_SCHEME = "gamerlogue"

/**
 * Resolves a desktop deep link — either an App Link (`https://app.gamerlogue.maicol07.it/game/1942`)
 * or a custom-scheme URI (`gamerlogue://game/1942`) — to a [NavKey], or null if unrecognized.
 */
fun parseDesktopDeepLink(rawUri: String): NavKey? {
    val trimmed = rawUri.trim()
    if (trimmed.equals("$CUSTOM_SCHEME://", ignoreCase = true)) {
        return appLinkDestination("/", null)
    }
    val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
    val pathAndQuery = when {
        uri.scheme.equals(CUSTOM_SCHEME, ignoreCase = true) -> {
            val hostPart = uri.host.orEmpty()
            val pathPart = uri.rawPath.orEmpty()
            val combined = "/$hostPart$pathPart".replace("//", "/")
            if (uri.rawQuery != null) "$combined?${uri.rawQuery}" else combined
        }
        uri.host.equals(APP_LINK_HOST, ignoreCase = true) -> {
            val pathPart = uri.rawPath.orEmpty().ifEmpty { "/" }
            if (uri.rawQuery != null) "$pathPart?${uri.rawQuery}" else pathPart
        }
        else -> return null
    }
    return appLinkDestination(pathAndQuery, uri.rawFragment)
}
