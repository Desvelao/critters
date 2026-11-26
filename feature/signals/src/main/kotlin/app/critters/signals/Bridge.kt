package app.critters.signals

import app.critters.sim.Mood
import app.critters.sim.PetEvent
import app.critters.data.isValidRoutineId
import app.critters.sim.RoutineId
import java.time.Instant

/** Largest value another app may send for minutes or steps. */
const val BRIDGE_MAX_VALUE = 1_000

/**
 * Turns what another app sent into a pet event, or null if it is not understood. Everything is
 * checked, because the sender is not trusted: unknown types, unknown moods, malformed routine ids, and
 * out-of-range numbers are all ignored.
 */
fun bridgeEvent(type: String?, value: Int, mood: String?, routine: String?, at: Instant): PetEvent? = when (type) {
    "water" -> PetEvent.WaterLogged(at)
    "breathe" -> PetEvent.Breathed(at)
    "focus" -> value.takeIf { it in 1..BRIDGE_MAX_VALUE }?.let { PetEvent.FocusCompleted(it, at) }
    "steps" -> value.takeIf { it in 1..BRIDGE_MAX_VALUE * 10 }?.let { PetEvent.StepsWalked(it, at) }
    "mood" -> Mood.entries.firstOrNull { it.name.equals(mood, ignoreCase = true) }?.let { PetEvent.MoodLogged(it, at) }
    // Only the id's shape is checked here; the tapper ignores routines that are unknown or turned off.
    "routine" -> routine?.takeIf(::isValidRoutineId)?.let { PetEvent.TagTapped(RoutineId(it), at) }
    else -> null
}
