package app.critters.minigames

import kotlin.random.Random

/**
 * Pet Simon: the pads light up in a growing sequence and the player repeats it. Each completed
 * round adds one step. A wrong tap ends the game; so does completing [maxLevel] rounds.
 * Score is the number of completed rounds, so a first-step mistake pays nothing.
 */
class SimonEngine(
    private val random: Random = Random.Default,
    val pads: Int = 4,
    val maxLevel: Int = 10,
) {
    private val steps = mutableListOf(random.nextInt(pads))

    /** The sequence to show for the current round. */
    val sequence: List<Int> get() = steps

    var inputIndex = 0
        private set
    var completed = 0
        private set
    var finished = false
        private set

    val score: Int get() = completed

    /** Returns true if the tap was right. Ignored once the game is over. */
    fun tap(pad: Int): Boolean {
        if (finished) return false
        if (pad != steps[inputIndex]) {
            finished = true
            return false
        }
        inputIndex++
        if (inputIndex == steps.size) {
            completed++
            inputIndex = 0
            if (completed >= maxLevel) finished = true else steps += random.nextInt(pads)
        }
        return true
    }
}
