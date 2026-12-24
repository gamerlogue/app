package it.maicol07.gamerlogue.services

import com.russhwolf.settings.Settings
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

/**
 * The value of [key] whatever its type. Settings have no type to ask for: Android keeps typed values (a getter of
 * another type throws), the desktop and the web only strings. So try the types the app writes, strings first.
 */
internal fun Settings.readValue(key: String): JsonPrimitive? {
    val readers = listOf<(String) -> JsonPrimitive?>(
        { getStringOrNull(it)?.let(::JsonPrimitive) },
        { getBooleanOrNull(it)?.let(::JsonPrimitive) },
        { getIntOrNull(it)?.let(::JsonPrimitive) },
        { getLongOrNull(it)?.let(::JsonPrimitive) },
    )
    return readers.firstNotNullOfOrNull { reader ->
        try {
            reader(key)
        } catch (_: ClassCastException) {
            null // Stored with another type on Android: try the next one.
        }
    }
}

/**
 * Writes [value] with the type it reads as, since one coming from the desktop or the web is always a string and
 * Android's typed getters throw on a string. Values the app stores as numbers are ints or epoch millis (longs, past
 * the int range); handles are the only free text, kept strings even when they look numeric.
 */
internal fun Settings.writeValue(key: String, value: JsonPrimitive) {
    val flag = value.booleanOrNull
    val number = value.longOrNull
    // ponytail: type inferred from the value; a typed spec per key if a free-text setting other than handles appears.
    when {
        key.endsWith(".${ServiceConnector.HANDLE_KEY}") -> putString(key, value.content)
        flag != null -> putBoolean(key, flag)
        number != null && number in Int.MIN_VALUE..Int.MAX_VALUE -> putInt(key, number.toInt())
        number != null -> putLong(key, number)
        else -> putString(key, value.content)
    }
}
