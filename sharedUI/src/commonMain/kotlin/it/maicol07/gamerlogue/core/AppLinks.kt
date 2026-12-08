package it.maicol07.gamerlogue.core

import androidx.navigation3.runtime.NavKey
import it.maicol07.gamerlogue.ui.navigation.navKeyOfPath
import it.maicol07.gamerlogue.ui.navigation.toPath

/**
 * Host of the deployed web app. Its addresses are verified App Links: Android opens them in the app where installed
 * (the intent filter in androidApp's manifest, `.well-known/assetlinks.json` among webApp's resources).
 */
const val APP_LINK_HOST = "app.gamerlogue.maicol07.it"

/** The web app's address of [key] (`https://…/game/1942`): what sharing hands out. Null for one no address reopens. */
fun appLink(key: NavKey): String? = key.toPath()?.let { "https://$APP_LINK_HOST$it" }

/**
 * The destination one of the app's links names, from its [fragment] when it has one (an address copied from the web
 * app's bar, `/#/game/1942`) or else from its [pathAndQuery] (a shared link, `/game/1942`).
 */
fun appLinkDestination(pathAndQuery: String, fragment: String?): NavKey? =
    navKeyOfPath(fragment?.takeIf { it.startsWith("/") } ?: pathAndQuery)
