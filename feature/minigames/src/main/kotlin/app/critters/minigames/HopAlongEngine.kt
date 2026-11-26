package app.critters.minigames

import kotlin.math.abs
import kotlin.random.Random

/**
 * Hop Along: an endless one-button runner. Obstacles scroll toward the critter; tap to jump. Heights
 * are in screen heights above the ground, x is 0..1 across. Hitting an obstacle ends the run; so does
 * the time limit. Score is the number of obstacles cleared.
 */
class HopAlongEngine(
    private val random: Random = Random.Default,
    val durationMs: Long = 30_000,
) {
    data class Obstacle(val x: Float, val passed: Boolean = false)

    var height = 0f
        private set
    private var velocity = 0f
    var score = 0
        private set
    var elapsedMs = 0L
        private set
    var hit = false
        private set
    private var current = emptyList<Obstacle>()
    val obstacles: List<Obstacle> get() = current

    val finished: Boolean get() = hit || elapsedMs >= durationMs
    val onGround: Boolean get() = height <= 0f && velocity <= 0f
    val secondsLeft: Int get() = ((durationMs - elapsedMs + 999) / 1000).toInt().coerceAtLeast(0)

    fun jump() {
        if (!finished && onGround) velocity = JUMP_SPEED
    }

    fun spawn(x: Float = 1.1f) {
        current = current + Obstacle(x)
    }

    fun tick(dtMs: Long) {
        if (finished) return
        val dt = dtMs.coerceIn(0, 100)
        elapsedMs += dt
        val s = dt / 1000f
        if (!onGround) {
            velocity -= GRAVITY * s
            height = maxOf(0f, height + velocity * s)
            if (height == 0f) velocity = 0f
        }
        val speed = 0.45f + 0.3f * elapsedMs / durationMs
        current = current.map { it.copy(x = it.x - speed * s) }.filter { it.x > -0.2f }
        if (current.isEmpty() || current.last().x < 1f - nextGap) {
            spawn()
            nextGap = 0.6f + 0.3f * random.nextFloat()
        }
        current = current.map { o ->
            if (!o.passed && o.x < CRITTER_X - HALF_WIDTH * 2) {
                score++
                o.copy(passed = true)
            } else o
        }
        if (current.any { abs(it.x - CRITTER_X) < HALF_WIDTH * 2 && height < OBSTACLE_H }) hit = true
    }

    private var nextGap = 0.7f

    companion object {
        const val CRITTER_X = 0.2f
        const val HALF_WIDTH = 0.04f
        const val OBSTACLE_H = 0.12f
        const val JUMP_SPEED = 1.35f
        const val GRAVITY = 3.2f
    }
}
