package app.critters.minigames

import kotlin.math.hypot
import kotlin.random.Random

/**
 * Pure logic for Bubble Pop, in a 0..1 square. Bubbles rise from the bottom; tapping a plain one
 * scores 1, tapping a spiky one costs 1 (never below zero). Bubbles that float away cost nothing.
 */
class BubblePopEngine(
    private val random: Random = Random.Default,
    val durationMs: Long = 25_000,
) {
    data class Bubble(val x: Float, val y: Float, val spiky: Boolean)

    var score = 0
        private set
    var elapsedMs = 0L
        private set
    private var current = emptyList<Bubble>()
    val bubbles: List<Bubble> get() = current

    private var sinceSpawn = 0L

    val finished: Boolean get() = elapsedMs >= durationMs
    val secondsLeft: Int get() = ((durationMs - elapsedMs + 999) / 1000).toInt().coerceAtLeast(0)

    fun spawn(x: Float, spiky: Boolean) {
        current = current + Bubble(x.coerceIn(RADIUS, 1f - RADIUS), 1f + RADIUS, spiky)
    }

    fun tick(dtMs: Long) {
        if (finished) return
        val dt = dtMs.coerceIn(0, 100)
        elapsedMs += dt
        sinceSpawn += dt
        // Spawns faster and rises faster as the round goes on.
        val progress = elapsedMs.toFloat() / durationMs
        if (sinceSpawn >= (700 - 300 * progress).toLong()) {
            sinceSpawn = 0
            spawn(random.nextFloat(), spiky = random.nextFloat() < SPIKY_CHANCE)
        }
        val dy = (0.22f + 0.2f * progress) * dt / 1000f
        current = current.map { it.copy(y = it.y - dy) }.filter { it.y > -RADIUS }
    }

    /**
     * Tap at ([x], [y]) in the unit square. [aspect] is width / height, so the hit area is round
     * on screen. Pops the topmost bubble hit; returns it, or null on a miss.
     */
    fun tap(x: Float, y: Float, aspect: Float = 1f): Bubble? {
        if (finished) return null
        val hit = current.lastOrNull { hypot((it.x - x) * aspect, it.y - y) <= RADIUS * HIT_SLACK } ?: return null
        current = current - hit
        score = if (hit.spiky) maxOf(0, score - 1) else score + 1
        return hit
    }

    companion object {
        const val RADIUS = 0.07f
        const val HIT_SLACK = 1.3f
        const val SPIKY_CHANCE = 0.25f
    }
}
