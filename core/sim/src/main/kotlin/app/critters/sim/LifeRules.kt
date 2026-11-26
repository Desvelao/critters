package app.critters.sim

import java.time.Duration
import java.time.Instant

/** Gentle rules: stats sag slowly, never below a floor, and the pet never dies or gets sick. */
class LifeRules : RuleSet {
    override val canDie: Boolean = false
    override val statFloor: Float = 10f

    override fun decayPerMinute(stage: Stage, asleep: Boolean): StatDelta =
        if (asleep) {
            StatDelta(hunger = -0.01f, happiness = -0.01f, energy = 0.30f, hygiene = -0.005f)
        } else {
            StatDelta(hunger = -0.05f, happiness = -0.04f, energy = -0.05f, hygiene = -0.03f)
        }

    override fun apply(state: PetState, event: PetEvent): PetState = when (event) {
        // Habit taps inside the cooldown are ignored (the journal still records a mood), so they can't be farmed.
        is PetEvent.WaterLogged ->
            if (!ready(state.lastWater, event.at, WATER_COOLDOWN)) state
            else state.adjust(this, hunger = 12f, health = 1f)
                .copy(waterCount = state.waterCount + 1, todayWater = state.todayWater + 1, lastWater = event.at)
        is PetEvent.Fed -> state.adjust(
            this,
            hunger = 20f,
            happiness = when (SpeciesInfo.reactionTo(state.species, event.food)) {
                FoodReaction.Loved -> 8f
                FoodReaction.Fine -> 3f
                FoodReaction.Disliked -> 0f
            },
        )
        is PetEvent.Cleaned -> state.adjust(this, hygiene = 30f, happiness = 2f)
        is PetEvent.FocusCompleted -> state.adjust(
            this,
            happiness = minOf(20f, event.minutes / 3f),
            energy = 4f,
            health = 1f,
        ).copy(focusMinutes = state.focusMinutes + event.minutes, todayFocus = state.todayFocus + event.minutes)
        is PetEvent.MoodLogged ->
            if (!ready(state.lastMood, event.at, MOOD_COOLDOWN)) state
            else state.adjust(this, happiness = 8f).copy(todayMood = state.todayMood + 1, lastMood = event.at)
        is PetEvent.Breathed -> state.adjust(this, happiness = 5f, energy = 3f)
        is PetEvent.TagTapped -> when (event.routine) {
            Routines.breakfast -> state.adjust(this, hunger = 25f, happiness = 4f)
            Routines.brushTeeth -> state.adjust(this, hygiene = 20f, happiness = 2f)
            Routines.walk -> state.adjust(this, happiness = 8f, energy = -2f)
            Routines.plants -> state.adjust(this, happiness = 6f)
            Routines.stretch -> state.adjust(this, happiness = 4f, energy = 3f, health = 1f)
            Routines.read -> state.adjust(this, happiness = 6f)
            Routines.tidy -> state.adjust(this, happiness = 5f, hygiene = 5f)
            // The user's own routines count for a little cheer; anything else unknown changes nothing.
            else -> if (Routines.isCustom(event.routine)) state.adjust(this, happiness = 4f) else state
        }
        is PetEvent.StepsWalked -> state.adjust(this, happiness = minOf(15f, event.count / 400f), energy = -1f)
        is PetEvent.BedtimeKept ->
            if (event.lateScreenMinutes <= 15) {
                state.adjust(this, happiness = 6f, energy = 15f).copy(steadyNights = state.steadyNights + 1)
            } else {
                // Late phone use only makes sleep lighter; it is never a punishment.
                state.adjust(this, energy = 5f)
            }
        is PetEvent.Slept -> state.copy(asleep = true)
        is PetEvent.WokeUp -> state.copy(asleep = false)
        is PetEvent.Played, is PetEvent.Healed, is PetEvent.MiniGameWon, is PetEvent.Spent -> state
    }

    override fun onMinute(state: PetState): PetState = state

    override fun evolve(state: PetState): Species? {
        val b = SpeciesInfo.branchesOf(state.species) ?: return state.species
        return when {
            state.balancedDays >= PERFECT_BALANCED_DAYS -> b.perfect
            state.steadyNights >= 4 -> b.restful
            else -> b.active
        }
    }

    /** True when [cooldown] has passed since [last]; a clock set backwards never locks the pet out. */
    private fun ready(last: Instant, at: Instant, cooldown: Duration): Boolean =
        at < last || Duration.between(last, at) >= cooldown

    companion object {
        /** Minimum gap between two rewarded water logs / mood check-ins. */
        val WATER_COOLDOWN: Duration = Duration.ofMinutes(30)
        val MOOD_COOLDOWN: Duration = Duration.ofHours(2)

        /**
         * Balanced days needed for the rare branch. A pet can be cared for on five days between
         * hatching and growing up (the egg day cannot count), so this asks for four of them.
         */
        const val PERFECT_BALANCED_DAYS = 4
    }
}
