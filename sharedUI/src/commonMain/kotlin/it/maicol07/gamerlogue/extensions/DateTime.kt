package it.maicol07.gamerlogue.extensions

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.intl.Locale
import com.raedghazal.kotlinx_datetime_ext.LocalDateTimeFormatter
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.sync__duration_hours
import gamerlogue.sharedui.generated.resources.sync__duration_minutes
import gamerlogue.sharedui.generated.resources.wrapped__hours_short
import it.maicol07.gamerlogue.data.MINUTES_PER_HOUR
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** A play time in [minutes] as "45 min", "12 h" or "12 h 30 min". */
@Composable
fun playedTimeText(minutes: Int): String {
    val hours = minutes / MINUTES_PER_HOUR
    val rest = minutes % MINUTES_PER_HOUR
    return when {
        hours == 0 -> stringResource(Res.string.sync__duration_minutes, rest)
        rest == 0 -> stringResource(Res.string.wrapped__hours_short, hours)
        else -> stringResource(Res.string.sync__duration_hours, hours, rest)
    }
}

/**
 * A backend timestamp (`2026-10-11T12:00:00+00:00`) as a local `dd/MM/yyyy` date, the format the
 * release dates use; null when [iso] is null or unparsable.
 */
@Composable
fun displayTimestamp(iso: String?, locale: Locale = LocalLocale.current): String? {
    val instant = iso?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return null
    val formatter = LocalDateTimeFormatter.ofPattern(
        "dd/MM/yyyy",
        com.raedghazal.kotlinx_datetime_ext.Locale.forLanguageTag(locale.toLanguageTag())
    )
    return formatter.format(instant.toLocalDateTime(TimeZoneContext.System.currentTimeZone()))
}
