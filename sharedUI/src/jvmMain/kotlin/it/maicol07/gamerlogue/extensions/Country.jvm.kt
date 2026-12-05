package it.maicol07.gamerlogue.extensions

import androidx.compose.ui.text.intl.Locale
import java.util.Locale as JavaLocale

actual fun countryName(alpha2: String, inLocale: Locale): String? =
    JavaLocale.Builder().setRegion(alpha2).build()
        .getDisplayCountry(JavaLocale.forLanguageTag(inLocale.asLanguageTag()))
        .takeIf { it.isNotBlank() && it != alpha2 }
