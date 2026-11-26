package app.critters.minigames

import kotlin.random.Random

/**
 * Balloon Pump: pump a balloon to bank more points, but each balloon pops after a hidden number of
 * pumps and a popped balloon loses its unbanked pumps. Bank before it pops. Score is the banked total.
 */
class BalloonEngine(
    private val random: Random = Random.Default,
    val balloons: Int = 5,
) {
    enum class Outcome { None, Popped, Banked }

    var balloon = 0
        private set
    var pumps = 0
        private set
    var score = 0
        private set
    var lastOutcome = Outcome.None
        private set

    private var limit = newLimit()
    val finished: Boolean get() = balloon >= balloons

    fun pump() {
        if (finished) return
        pumps++
        if (pumps >= limit) {
            lastOutcome = Outcome.Popped
            next()
        } else {
            lastOutcome = Outcome.None
        }
    }

    fun bank() {
        if (finished || pumps == 0) return
        score += pumps
        lastOutcome = Outcome.Banked
        next()
    }

    private fun next() {
        balloon++
        pumps = 0
        limit = newLimit()
    }

    private fun newLimit() = random.nextInt(MIN_LIMIT, MAX_LIMIT + 1)

    companion object {
        const val MIN_LIMIT = 3
        const val MAX_LIMIT = 12
    }
}
