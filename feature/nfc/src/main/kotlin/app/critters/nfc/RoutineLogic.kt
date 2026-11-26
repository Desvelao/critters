package app.critters.nfc

import app.critters.data.isValidRoutineId
import app.critters.sim.RoutineId
import java.time.Instant
import java.time.ZoneId

const val ROUTINE_SCHEME = "petroutine"
private const val PREFIX = "$ROUTINE_SCHEME://r/"

/** The same routine only counts once in this window, so a tag cannot be farmed by tapping it. */
const val ROUTINE_COOLDOWN_MS = 20L * 60 * 1000

/** What is written on a tag for a routine. */
fun routineUri(routine: RoutineId): String = PREFIX + routine.id

/**
 * The routine a tag stands for, or null if the text is not one of ours. Only the id's shape is checked here;
 * whether that routine exists and is turned on is decided when it is tapped.
 */
fun routineFromUri(uri: String?): RoutineId? {
    if (uri == null || !uri.startsWith(PREFIX)) return null
    val id = uri.removePrefix(PREFIX)
    return if (isValidRoutineId(id)) RoutineId(id) else null
}

enum class DayRelation { Today, Yesterday, Earlier }

/** Where [at] falls compared with today, in the user's time zone. */
fun dayRelation(at: Instant, now: Instant, zone: ZoneId): DayRelation {
    val day = at.atZone(zone).toLocalDate()
    val today = now.atZone(zone).toLocalDate()
    return when (day) {
        today -> DayRelation.Today
        today.minusDays(1) -> DayRelation.Yesterday
        else -> DayRelation.Earlier
    }
}

fun cooldownPassed(lastMillis: Long?, nowMillis: Long): Boolean =
    lastMillis == null || nowMillis - lastMillis >= ROUTINE_COOLDOWN_MS || nowMillis < lastMillis
