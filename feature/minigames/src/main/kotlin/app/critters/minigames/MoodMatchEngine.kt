package app.critters.minigames

import app.critters.creatures.Creatures
import app.critters.creatures.Expression
import app.critters.sim.Species
import kotlin.random.Random

/** Mood Match: a critter shows a face; pick the mood that matches it. Eight rounds, three choices. */
class MoodMatchEngine(
    private val random: Random = Random.Default,
    val rounds: Int = 8,
) {
    data class Round(val species: Species, val mood: Expression, val options: List<Expression>)

    var round = 0
        private set
    var score = 0
        private set
    var lastWasCorrect: Boolean? = null
        private set
    var current: Round = makeRound()
        private set

    val finished: Boolean get() = round >= rounds

    fun answer(mood: Expression) {
        if (finished) return
        val correct = mood == current.mood
        if (correct) score++
        lastWasCorrect = correct
        round++
        if (!finished) current = makeRound()
    }

    private fun makeRound(): Round {
        val species = Creatures.species[random.nextInt(Creatures.species.size)]
        val all = Expression.entries
        val mood = all[random.nextInt(all.size)]
        val options = (listOf(mood) + (all - mood).shuffled(random).take(2)).shuffled(random)
        return Round(species, mood, options)
    }
}
