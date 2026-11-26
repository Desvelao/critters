package app.critters.data

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/** Length of the ambient loop. Every partial is snapped to a whole number of cycles so the loop has no seam. */
const val AMBIENT_SECONDS = 16
private const val CHORD_SECONDS = 4

// Cmaj7, Am7, Fmaj7, G6: a calm, resolving progression.
private val CHORDS = listOf(
    listOf(261.63, 329.63, 392.00, 493.88),
    listOf(220.00, 261.63, 329.63, 392.00),
    listOf(174.61, 220.00, 261.63, 329.63),
    listOf(196.00, 246.94, 293.66, 329.63),
)

/**
 * Builds a soft, slow pad from sine waves with no sound files. Each chord fades in and out over eight seconds,
 * overlapping its neighbours, and the last chord wraps around into the first. Quiet on purpose (peak about 25%).
 */
fun synthAmbient(sampleRate: Int = SAMPLE_RATE): ShortArray {
    val n = sampleRate * AMBIENT_SECONDS
    val out = ShortArray(n)
    val window = 2.0 * CHORD_SECONDS
    for (i in 0 until n) {
        val t = i.toDouble() / sampleRate
        var v = 0.0
        CHORDS.forEachIndexed { k, chord ->
            val local = ((t - k * CHORD_SECONDS) % AMBIENT_SECONDS + AMBIENT_SECONDS) % AMBIENT_SECONDS
            if (local < window) {
                val s = sin(PI * local / window)
                val envelope = s * s
                for (hz in chord) {
                    val snapped = (hz * AMBIENT_SECONDS).roundToInt().toDouble() / AMBIENT_SECONDS
                    v += sin(2 * PI * snapped * t) * envelope
                }
            }
        }
        // Gentle shimmer: one slow swell per loop.
        val swell = 0.85 + 0.15 * sin(2 * PI * t / AMBIENT_SECONDS * 2)
        out[i] = (v / 4.0 * swell * 0.25 * Short.MAX_VALUE).toInt().toShort()
    }
    return out
}

/** Largest absolute jump between neighbouring samples; used to check the loop is smooth. */
internal fun ShortArray.maxStep(): Int = (1 until size).maxOf { abs(this[it] - this[it - 1]) }
