package app.critters.minigames

import kotlin.random.Random

/** Number Nibble: ten quick sums, three answers each. They get a little harder as you go. */
class NumberNibbleEngine(
    private val random: Random = Random.Default,
    val rounds: Int = 10,
) {
    data class Question(val a: Int, val b: Int, val plus: Boolean, val options: List<Int>) {
        val answer: Int get() = if (plus) a + b else a - b
        val text: String get() = "$a ${if (plus) "+" else "−"} $b"
    }

    var round = 0
        private set
    var score = 0
        private set
    var lastWasCorrect: Boolean? = null
        private set
    var question: Question = makeQuestion(0)
        private set

    val finished: Boolean get() = round >= rounds

    fun answer(value: Int) {
        if (finished) return
        val correct = value == question.answer
        if (correct) score++
        lastWasCorrect = correct
        round++
        if (!finished) question = makeQuestion(round)
    }

    private fun makeQuestion(index: Int): Question {
        val max = 5 + index
        val plus = index < 4 || random.nextBoolean()
        var a = random.nextInt(1, max + 1)
        var b = random.nextInt(1, max + 1)
        if (!plus && b > a) a = b.also { b = a }
        val answer = if (plus) a + b else a - b
        val options = mutableSetOf(answer)
        while (options.size < 3) {
            val d = random.nextInt(1, 4) * if (random.nextBoolean()) 1 else -1
            if (answer + d >= 0) options += answer + d
        }
        return Question(a, b, plus, options.shuffled(random))
    }
}
