package app.critters.sim

enum class DeathMode { Off, Dies, RunsAway }

/** Scales how fast needs fall. */
enum class Difficulty(val decay: Float) { Easy(0.6f), Normal(1f), Hard(1.5f) }

/** Strict rules: faster decay, care mistakes, poop and sickness, optional death. */
class ClassicRules(
    private val deathMode: DeathMode = DeathMode.Off,
    private val difficulty: Difficulty = Difficulty.Normal,
    override val paused: Boolean = false,
) : RuleSet {
    override val canDie: Boolean = deathMode != DeathMode.Off

    override fun decayPerMinute(stage: Stage, asleep: Boolean): StatDelta {
        val d = if (asleep) {
            StatDelta(hunger = -0.06f, happiness = -0.04f, energy = 0.35f, hygiene = -0.03f)
        } else {
            StatDelta(hunger = -0.20f, happiness = -0.15f, energy = -0.10f, hygiene = -0.10f)
        }
        val k = difficulty.decay
        // Only losses are scaled; resting energy gain is not.
        fun scale(v: Float) = if (v < 0f) v * k else v
        return StatDelta(scale(d.hunger), scale(d.happiness), scale(d.energy), scale(d.hygiene))
    }

    override fun apply(state: PetState, event: PetEvent): PetState = when (event) {
        is PetEvent.Fed -> {
            val (h, joy) = when (SpeciesInfo.reactionTo(state.species, event.food)) {
                FoodReaction.Loved -> 30f to 10f
                FoodReaction.Fine -> 30f to 3f
                FoodReaction.Disliked -> 20f to -3f
            }
            val fatten = if (event.food == Foods.cake) 2 else 1
            state.adjust(this, hunger = h, happiness = joy).copy(weight = state.weight + fatten)
        }
        is PetEvent.Played -> state.adjust(this, happiness = 20f, energy = -10f, hunger = -5f)
            .copy(playCount = state.playCount + 1, weight = maxOf(1, state.weight - 1))
        is PetEvent.Cleaned -> state.adjust(this, hygiene = 100f, happiness = 2f).copy(poop = 0)
        is PetEvent.Healed -> state.adjust(this, health = 25f).copy(sick = false)
        is PetEvent.MiniGameWon -> state.adjust(this, happiness = 10f, energy = -5f)
            .copy(coins = state.coins + event.score, playCount = state.playCount + 1)
        is PetEvent.Spent -> state.copy(coins = maxOf(0, state.coins - event.coins))
        is PetEvent.Slept -> state.copy(asleep = true)
        is PetEvent.WokeUp -> state.copy(asleep = false)
        else -> state
    }

    override fun onMinute(state: PetState): PetState {
        var s = state
        // Poop every 4 pet-hours while awake.
        if (!s.asleep && s.ageMinutes % 240L == 0L) s = s.copy(poop = minOf(3, s.poop + 1))
        // Dirt makes pets sick.
        if (!s.sick && (s.hygiene <= 5f || s.poop >= 3)) s = s.copy(sick = true)
        // Neglect: count one care mistake each time a need falls below the line.
        val neglecting = !s.asleep && s.lowestStat < NEGLECT_LINE
        if (neglecting && !s.neglecting) s = s.copy(careMistakes = s.careMistakes + 1)
        s = s.copy(neglecting = neglecting)
        // Health drains while sick or starving, and recovers slowly when everything is fine.
        s = when {
            s.sick || s.lowestStat <= 0f -> s.adjust(this, health = -0.15f)
            s.lowestStat > 50f -> s.adjust(this, health = 0.05f)
            else -> s
        }
        if (s.health <= 0f) {
            s = when (deathMode) {
                DeathMode.Dies -> s.copy(gone = Gone.Died)
                DeathMode.RunsAway -> s.copy(gone = Gone.RanAway)
                DeathMode.Off -> s
            }
        }
        // Without death, health bottoms out at 1 instead of hitting zero.
        if (deathMode == DeathMode.Off && s.health < 1f) s = s.copy(health = 1f)
        return s
    }

    override fun evolve(state: PetState): Species? {
        val b = SpeciesInfo.branchesOf(state.species) ?: return state.species
        return when {
            state.careMistakes == 0 -> b.perfect
            state.playCount > state.restMinutes / 60 -> b.active
            else -> b.restful
        }
    }

    companion object {
        const val NEGLECT_LINE = 20f
    }
}
