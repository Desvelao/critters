package app.critters.signals

import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

/** How long the "night" lasts after the chosen bedtime. */
const val NIGHT_HOURS = 8L

/** The most recent bedtime at or before [now]. */
fun lastBedtime(now: ZonedDateTime, minuteOfDay: Int): ZonedDateTime {
    var b = now.toLocalDate().atStartOfDay(now.zone).plusMinutes(minuteOfDay.toLong())
    if (b.isAfter(now)) b = b.minusDays(1)
    return b
}

/** The most recent night whose window has already ended. */
fun lastCompletedBedtime(now: ZonedDateTime, minuteOfDay: Int): ZonedDateTime =
    lastBedtime(now.minusHours(NIGHT_HOURS), minuteOfDay)

/** Whole minutes of [from, to] that fall inside the night starting at [bedtime]. */
fun lateMinutes(from: Instant, to: Instant, bedtime: ZonedDateTime): Int {
    val winStart = bedtime.toInstant()
    val winEnd = winStart.plus(Duration.ofHours(NIGHT_HOURS))
    val start = maxOf(from, winStart)
    val end = minOf(to, winEnd)
    return if (end.isAfter(start)) Duration.between(start, end).toMinutes().toInt() else 0
}

fun formatMinuteOfDay(minute: Int): String = "%02d:%02d".format(minute / 60, minute % 60)
