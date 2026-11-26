package app.critters.minigames

import kotlin.random.Random

/**
 * Peekaboo: critters pop out of a 3x3 grid of holes for a moment. Tap a friend to score 1; a grumpy
 * one costs 1 (never below zero). Pop-ups get quicker as the round goes on.
 */
class PeekabooEngine(
    private val random: Random = Random.Default,
    val durationMs: Long = 25_000,
) {
    data class Popper(val grumpy: Boolean, val leftMs: Long)

    private val holes = arrayOfNulls<Popper>(HOLES)
    var score = 0
        private set
    var elapsedMs = 0L
        private set
    private var sinceSpawn = 0L

    val finished: Boolean get() = elapsedMs >= durationMs
    val secondsLeft: Int get() = ((durationMs - elapsedMs + 999) / 1000).toInt().coerceAtLeast(0)

    fun popperAt(hole: Int): Popper? = holes.getOrNull(hole)

    fun spawn(hole: Int, grumpy: Boolean, forMs: Long = 1_100) {
        if (hole in holes.indices && holes[hole] == null) holes[hole] = Popper(grumpy, forMs)
    }

    fun tick(dtMs: Long) {
        if (finished) return
        val dt = dtMs.coerceIn(0, 100)
        elapsedMs += dt
        sinceSpawn += dt
        for (i in holes.indices) {
            val p = holes[i] ?: continue
            holes[i] = if (p.leftMs - dt <= 0) null else p.copy(leftMs = p.leftMs - dt)
        }
        val progress = elapsedMs.toFloat() / durationMs
        if (sinceSpawn >= (900 - 400 * progress).toLong()) {
            sinceSpawn = 0
            val empty = holes.indices.filter { holes[it] == null }
            if (empty.isNotEmpty()) {
                spawn(empty[random.nextInt(empty.size)], random.nextFloat() < GRUMPY_CHANCE, (1_200 - 500 * progress).toLong())
            }
        }
    }

    /** Returns the popper that was tapped, or null if the hole was empty. */
    fun tap(hole: Int): Popper? {
        if (finished) return null
        val p = holes.getOrNull(hole) ?: return null
        holes[hole] = null
        score = if (p.grumpy) maxOf(0, score - 1) else score + 1
        return p
    }

    companion object {
        const val HOLES = 9
        const val GRUMPY_CHANCE = 0.25f
    }
}
