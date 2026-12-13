package it.maicol07.gamerlogue.services

// Stores block cross-origin iframe embedding / JS injection on the web — feature unavailable here.
actual val isServiceSyncSupported: Boolean = false

// Service sync is unsupported on web: there is no WebView, so no cookies of its own.
actual suspend fun serviceCookies(url: String): Map<String, String> = emptyMap()

actual suspend fun clearServiceCookies(url: String) = Unit
