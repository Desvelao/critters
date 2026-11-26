package app.critters.minigames

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Stack the Snacks: a snack swings left and right above a tower; tap to drop it. Only the part that
 * overlaps the block below stays, so the tower narrows with every sloppy drop. A near-perfect drop
 * keeps the full width. No overlap ends the game, as does reaching [maxLevel]. Score is the height.
 */
class StackEngine(
    baseLeft: Float = 0.3f,
    baseWidth: Float = 0.4f,
    val maxLevel: Int = 15,
) {
    data class Block(val left: Float, val width: Float)

    private val tower = mutableListOf(Block(baseLeft, baseWidth))
    val blocks: List<Block> get() = tower
    val top: Block get() = tower.last()

    var swingX = 0f
        private set
    private var dir = 1f

    /** Height of the tower above its base. */
    var score = 0
        private set
    var finished = false
        private set
    var lastWasPerfect = false
        private set

    fun tick(dtMs: Long) {
        if (finished) return
        val speed = 0.5f + 0.04f * score
        swingX += dir * speed * dtMs.coerceIn(0, 100) / 1000f
        val maxX = 1f - top.width
        if (swingX >= maxX) { swingX = maxX; dir = -1f }
        if (swingX <= 0f) { swingX = 0f; dir = 1f }
    }

    fun drop() {
        if (finished) return
        val left = max(swingX, top.left)
        val right = min(swingX + top.width, top.left + top.width)
        if (right - left <= MIN_OVERLAP) {
            finished = true
            return
        }
        lastWasPerfect = abs(swingX - top.left) <= PERFECT
        tower += if (lastWasPerfect) top else Block(left, right - left)
        score++
        if (score >= maxLevel) finished = true
        swingX = swingX.coerceIn(0f, 1f - top.width)
    }

    companion object {
        const val PERFECT = 0.015f
        const val MIN_OVERLAP = 0.005f
    }
}
