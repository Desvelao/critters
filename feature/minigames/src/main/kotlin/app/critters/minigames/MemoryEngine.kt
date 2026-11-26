package app.critters.minigames

import kotlin.random.Random

/**
 * Classic memory: find all pairs. Fewer moves score more. After a mismatch the two cards stay
 * face up until [resolveMismatch] is called, so the screen can show them for a moment.
 */
class MemoryEngine(random: Random = Random.Default, symbols: List<String> = SYMBOLS.take(6)) {
    val cards: List<String> = (symbols + symbols).shuffled(random)

    private val matched = BooleanArray(cards.size)
    private val faceUp = mutableListOf<Int>()

    var moves = 0
        private set

    val mismatch: Boolean get() = faceUp.size == 2 && cards[faceUp[0]] != cards[faceUp[1]]
    val finished: Boolean get() = matched.all { it }

    fun isUp(i: Int) = matched[i] || i in faceUp
    fun isMatched(i: Int) = matched[i]

    fun flip(i: Int) {
        if (i !in cards.indices || isUp(i) || mismatch) return
        faceUp += i
        if (faceUp.size == 2) {
            moves++
            if (!mismatch) {
                matched[faceUp[0]] = true
                matched[faceUp[1]] = true
                faceUp.clear()
            }
        }
    }

    fun resolveMismatch() {
        if (mismatch) faceUp.clear()
    }

    /** 1 to 10 coins: perfect play (one move per pair) is 10. */
    val score: Int get() = (cards.size / 2 + 10 - moves).coerceIn(1, 10)

    companion object {
        val SYMBOLS = listOf("🍓", "🍪", "🐟", "🌸", "⭐", "🎈", "🍄", "🧁")
    }
}
