package app.critters.minigames

import kotlin.math.abs
import kotlin.random.Random

/**
 * Pure game logic for Snack Catch, in a 0..1 square. Time and randomness are passed in, so the
 * game is deterministic under test. A caught snack scores 1; a caught yucky one costs 1 (never
 * below zero). Missed snacks are simply gone, with no penalty.
 */
class SnackCatchEngine(
    private val random: Random = Random.Default,
    val durationMs: Long = 30_000,
) {
    data class Snack(val x: Float, val y: Float, val good: Boolean)

    var basketX = 0.5f
        private set
    var score = 0
        private set
    var elapsedMs = 0L
        private set
    private var current = emptyList<Snack>()
    val snacks: List<Snack> get() = current

    private var sinceSpawn = 0L

    val finished: Boolean get() = elapsedMs >= durationMs
    val secondsLeft: Int get() = ((durationMs - elapsedMs + 999) / 1000).toInt().coerceAtLeast(0)

    fun moveBasket(x: Float) {
        basketX = x.coerceIn(HALF_BASKET, 1f - HALF_BASKET)
    }

    fun spawn(x: Float, good: Boolean) {
        current = current + Snack(x.coerceIn(0.05f, 0.95f), 0f, good)
    }

    fun tick(dtMs: Long) {
        if (finished) return
        val dt = dtMs.coerceIn(0, 100)
        elapsedMs += dt
        sinceSpawn += dt
        // Gets a little faster as the game goes on.
        val dy = (0.32f + 0.25f * elapsedMs / durationMs) * dt / 1000f
        if (sinceSpawn >= SPAWN_EVERY_MS) {
            sinceSpawn = 0
            spawn(random.nextFloat(), good = random.nextFloat() > BAD_CHANCE)
        }
        val remaining = mutableListOf<Snack>()
        for (snack in current) {
            val moved = snack.copy(y = snack.y + dy)
            val inBasket = moved.y >= CATCH_Y && abs(moved.x - basketX) <= HALF_BASKET
            when {
                inBasket -> score = if (moved.good) score + 1 else maxOf(0, score - 1)
                moved.y <= 1.05f -> remaining += moved
            }
        }
        current = remaining
    }

    companion object {
        const val HALF_BASKET = 0.12f
        const val CATCH_Y = 0.9f
        const val SPAWN_EVERY_MS = 650L
        const val BAD_CHANCE = 0.25f
    }
}
