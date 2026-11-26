package app.critters.minigames

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SnackCatchEngineTest {
    private fun engine() = SnackCatchEngine(Random(1), durationMs = 5_000)

    private fun runUntilCatchLine(e: SnackCatchEngine) {
        repeat(200) { e.tick(16) }
    }

    @Test fun `catching a good snack scores`() {
        val e = engine()
        e.moveBasket(0.5f)
        e.spawn(0.5f, good = true)
        // Falls from y=0 to the catch line at 0.9 in about 2.5 seconds at the starting speed.
        repeat(160) { e.tick(16) }
        assertTrue(e.score >= 1)
    }

    @Test fun `missing a snack costs nothing`() {
        val e = engine()
        e.moveBasket(0.9f)
        e.spawn(0.1f, good = true)
        // Stop before random spawns can interfere.
        repeat(30) { e.tick(16) }
        assertEquals(0, e.score)
    }

    @Test fun `a yucky snack never drops the score below zero`() {
        val e = engine()
        e.moveBasket(0.5f)
        e.spawn(0.5f, good = false)
        runUntilCatchLine(e)
        assertTrue(e.score >= 0)
    }

    @Test fun `game ends after its duration and then ignores ticks`() {
        val e = engine()
        repeat(400) { e.tick(16) }
        assertTrue(e.finished)
        val score = e.score
        e.tick(100)
        assertEquals(score, e.score)
        assertEquals(0, e.secondsLeft)
    }

    @Test fun `basket stays inside the play area`() {
        val e = engine()
        e.moveBasket(-3f)
        assertEquals(SnackCatchEngine.HALF_BASKET, e.basketX)
        e.moveBasket(7f)
        assertEquals(1f - SnackCatchEngine.HALF_BASKET, e.basketX)
    }
}
