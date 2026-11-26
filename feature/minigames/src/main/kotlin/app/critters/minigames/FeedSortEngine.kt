package app.critters.minigames

import kotlin.random.Random

enum class Taste { Sweet, Salty, Yucky }

/**
 * Feed Sort: one snack at a time, tap the bowl it belongs in before the timer runs out. The timer
 * shrinks with every right answer. A wrong bowl or a timeout is a mistake; [lives] mistakes end the
 * game, as does serving [totalItems] snacks. Score is the number sorted correctly.
 */
class FeedSortEngine(
    private val random: Random = Random.Default,
    val totalItems: Int = 20,
    val lives: Int = 3,
) {
    data class Item(val emoji: String, val taste: Taste)

    var current: Item = nextItem()
        private set
    var score = 0
        private set
    var mistakes = 0
        private set
    var served = 0
        private set

    /** Time allowed for the current snack: 3 s at first, 1.2 s at the fastest. */
    val limitMs: Long get() = (START_LIMIT_MS - STEP_MS * score).coerceAtLeast(MIN_LIMIT_MS)
    var timeLeftMs = limitMs
        private set

    /** The last answer was right (true), wrong or too slow (false), or there is none yet (null). */
    var lastWasCorrect: Boolean? = null
        private set

    val finished: Boolean get() = mistakes >= lives || served >= totalItems
    val livesLeft: Int get() = (lives - mistakes).coerceAtLeast(0)

    fun sort(bowl: Taste) {
        if (finished) return
        if (bowl == current.taste) {
            score++
            advance(correct = true)
        } else {
            advance(correct = false)
        }
    }

    fun tick(dtMs: Long) {
        if (finished) return
        timeLeftMs -= dtMs.coerceIn(0, 100)
        if (timeLeftMs <= 0) advance(correct = false)
    }

    private fun advance(correct: Boolean) {
        lastWasCorrect = correct
        if (!correct) mistakes++
        served++
        if (!finished) {
            current = nextItem()
            timeLeftMs = limitMs
        }
    }

    private fun nextItem(): Item {
        val taste = Taste.entries[random.nextInt(Taste.entries.size)]
        val options = ITEMS.getValue(taste)
        return Item(options[random.nextInt(options.size)], taste)
    }

    companion object {
        const val START_LIMIT_MS = 3_000L
        const val MIN_LIMIT_MS = 1_200L
        const val STEP_MS = 100L
        val ITEMS = mapOf(
            Taste.Sweet to listOf("🍓", "🍪", "🧁", "🍩"),
            Taste.Salty to listOf("🥨", "🍟", "🧀", "🥓"),
            Taste.Yucky to listOf("🧦", "🪨", "🐛", "🥫"),
        )
    }
}
