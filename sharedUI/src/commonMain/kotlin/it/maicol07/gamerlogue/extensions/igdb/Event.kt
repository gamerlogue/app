package it.maicol07.gamerlogue.extensions.igdb

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.intl.Locale
import at.released.igdbclient.model.Event
import com.raedghazal.kotlinx_datetime_ext.LocalDateTimeFormatter
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * The event's span as `dd/MM/yyyy - dd/MM/yyyy`, collapsed to a single date for same-day events.
 *
 * IGDB leaves `end_time` unset on a good share of events, so the end is optional.
 */
@Composable
fun Event.dateRangeLabel(locale: Locale = LocalLocale.current): String {
    val start = start_time?.let { formatDay(it.getEpochSecond(), locale) } ?: return "TBA"
    val end = end_time?.let { formatDay(it.getEpochSecond(), locale) }
    return if (end == null || end == start) start else "$start - $end"
}

/**
 * Like [dateRangeLabel] but with the time of day, in the device's time zone — the header shows the
 * event's own [Event.time_zone] separately.
 */
@Composable
fun Event.dateTimeRangeLabel(locale: Locale = LocalLocale.current): String {
    val start = start_time?.let { format(it.getEpochSecond(), DateTimePattern, TimeZoneContext.System.currentTimeZone(), locale) }
        ?: return "TBA"
    val end = end_time?.let { format(it.getEpochSecond(), DateTimePattern, TimeZoneContext.System.currentTimeZone(), locale) }
    return if (end == null) start else "$start - $end"
}

/** A start stored as epoch seconds, like [dateTimeRangeLabel]'s start, for events kept without their [Event]. */
@Composable
fun eventStartLabel(epochSeconds: Long, locale: Locale = LocalLocale.current): String =
    format(epochSeconds, DateTimePattern, TimeZoneContext.System.currentTimeZone(), locale)

/** The year the event starts in, in UTC like [dateRangeLabel], or null when it has no date. */
fun Event.startYear(): Int? =
    start_time?.let { Instant.fromEpochSeconds(it.getEpochSecond()).toLocalDateTime(TimeZone.UTC).year }

/** The game list destination scoped to this event. */
val Event.gamesNavKey: RootNavTree.GameList
    get() = RootNavTree.GameList(
        section = null,
        eventId = id.toInt(),
        eventName = name,
        preset = null,
        libraryStatus = null,
        libraryUserId = null,
        pick = null,
    )

private const val DatePattern = "dd/MM/yyyy"
private const val DateTimePattern = "dd/MM/yyyy HH:mm"

private fun formatDay(epochSeconds: Long, locale: Locale) =
    format(epochSeconds, DatePattern, TimeZone.UTC, locale)

private fun format(epochSeconds: Long, pattern: String, timeZone: TimeZone, locale: Locale): String {
    val formatter = LocalDateTimeFormatter.ofPattern(
        pattern,
        com.raedghazal.kotlinx_datetime_ext.Locale.forLanguageTag(locale.toLanguageTag())
    )
    return formatter.format(Instant.fromEpochSeconds(epochSeconds).toLocalDateTime(timeZone))
}
