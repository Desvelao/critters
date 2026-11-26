package app.critters.sim

import java.time.Instant

enum class Stage { Egg, Baby, Child, Adult }

enum class Species { Mochi, Puffi, Bunbun, Kero, Kumo, Pip, Drako, Nyu }

enum class Mood { Great, Good, Okay, Low, Rough }

enum class Gone { Died, RanAway }

@JvmInline
value class FoodId(val id: String)

@JvmInline
value class RoutineId(val id: String)

/** Per-minute change of the four basic stats (negative = decay). */
data class StatDelta(
    val hunger: Float = 0f,
    val happiness: Float = 0f,
    val energy: Float = 0f,
    val hygiene: Float = 0f,
)

/** Ages (in minutes of pet age) at which a pet moves to the next stage. */
data class StageSchedule(
    val babyAt: Long = DAY,
    val childAt: Long = 3 * DAY,
    val adultAt: Long = 7 * DAY,
) {
    fun stageFor(ageMinutes: Long): Stage = when {
        ageMinutes < babyAt -> Stage.Egg
        ageMinutes < childAt -> Stage.Baby
        ageMinutes < adultAt -> Stage.Child
        else -> Stage.Adult
    }

    companion object {
        const val DAY = 24L * 60L
    }
}

/**
 * Everything the simulation knows about the pet. Stats run 0..100 (100 = best; `hunger` is
 * fullness, so 100 means well fed).
 */
data class PetState(
    val species: Species = Species.Mochi,
    val stage: Stage = Stage.Egg,
    val hunger: Float = 80f,
    val happiness: Float = 80f,
    val energy: Float = 80f,
    val hygiene: Float = 80f,
    val health: Float = 100f,
    val ageMinutes: Long = 0,
    val weight: Int = 5,
    val asleep: Boolean = false,
    val sick: Boolean = false,
    val poop: Int = 0,
    val careMistakes: Int = 0,
    val neglecting: Boolean = false,
    val gone: Gone? = null,
    val coins: Int = 0,
    // Evolution counters, shared by both flavors (each flavor feeds the ones it cares about).
    val playCount: Int = 0,
    val restMinutes: Int = 0,
    val focusMinutes: Int = 0,
    val waterCount: Int = 0,
    val steadyNights: Int = 0,
    val balancedDays: Int = 0,
    // "Today" counters, reset every pet day.
    val todayWater: Int = 0,
    val todayFocus: Int = 0,
    val todayMood: Int = 0,
    // When the pet last got a reward for water / a mood check-in (EPOCH = never); used for cooldowns.
    val lastWater: Instant = Instant.EPOCH,
    val lastMood: Instant = Instant.EPOCH,
    val lastUpdated: Instant = Instant.EPOCH,
) {
    val lowestStat: Float get() = minOf(hunger, happiness, energy, hygiene)
}

sealed interface PetEvent {
    val at: Instant

    // shared
    data class Fed(val food: FoodId, override val at: Instant) : PetEvent
    data class Cleaned(override val at: Instant) : PetEvent
    data class Slept(override val at: Instant) : PetEvent
    data class WokeUp(override val at: Instant) : PetEvent

    // classic
    data class Played(override val at: Instant) : PetEvent
    data class Healed(override val at: Instant) : PetEvent
    data class MiniGameWon(val score: Int, override val at: Instant) : PetEvent
    data class Spent(val coins: Int, override val at: Instant) : PetEvent

    // life
    data class StepsWalked(val count: Int, override val at: Instant) : PetEvent
    data class FocusCompleted(val minutes: Int, override val at: Instant) : PetEvent
    data class WaterLogged(override val at: Instant) : PetEvent
    data class MoodLogged(val mood: Mood, override val at: Instant) : PetEvent
    data class Breathed(override val at: Instant) : PetEvent
    data class BedtimeKept(val lateScreenMinutes: Int, override val at: Instant) : PetEvent
    data class TagTapped(val routine: RoutineId, override val at: Instant) : PetEvent
}

interface RuleSet {
    /** Strict for Classic, gentle for Life. */
    fun decayPerMinute(stage: Stage, asleep: Boolean): StatDelta

    fun apply(state: PetState, event: PetEvent): PetState

    /** Called once per simulated minute after decay; handles mistakes, poop, sickness and fate. */
    fun onMinute(state: PetState): PetState

    /** Picks the adult species when a child grows up, or null to stay as is. */
    fun evolve(state: PetState): Species?

    val canDie: Boolean

    /** Vacation mode: time passes without the pet changing at all. */
    val paused: Boolean get() = false

    /** Stats never drop below this (Life keeps pets from ever hitting rock bottom). */
    val statFloor: Float get() = 0f
}
