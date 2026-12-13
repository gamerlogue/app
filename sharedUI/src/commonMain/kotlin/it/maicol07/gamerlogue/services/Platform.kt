package it.maicol07.gamerlogue.services

/**
 * Whether the linked-services WebView automation works on this platform.
 *
 * False on web: the WebView is a cross-origin iframe there, so stores block embedding/JS injection.
 * Users are pointed to the Android/desktop app instead.
 */
expect val isServiceSyncSupported: Boolean

/** Name to value of the service-sync WebView's cookies for [url], HttpOnly ones included. */
expect suspend fun serviceCookies(url: String): Map<String, String>

/** Removes the service-sync WebView's cookies for [url], so the next connect starts logged out. */
expect suspend fun clearServiceCookies(url: String)
