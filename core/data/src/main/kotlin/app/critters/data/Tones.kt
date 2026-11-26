package app.critters.data

import app.critters.sim.Sound
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

const val SAMPLE_RATE = 22_050

private data class Note(val hz: Double, val ms: Int)

private fun notes(sound: Sound): List<Note> = when (sound) {
    Sound.Pop -> listOf(Note(660.0, 90))
    Sound.Happy -> listOf(Note(523.0, 110), Note(784.0, 170))
    Sound.Hatch -> listOf(Note(523.0, 100), Note(659.0, 100), Note(784.0, 100), Note(1047.0, 260))
    Sound.Chime -> listOf(Note(880.0, 320))
}

/**
 * Builds a soft bell-like effect from sine waves with a quick decay, so no sound files are needed.
 * Kept quiet on purpose (peak about 40% of full scale).
 */
fun synth(sound: Sound, sampleRate: Int = SAMPLE_RATE): ShortArray {
    val out = ArrayList<Short>()
    for (note in notes(sound)) {
        val n = sampleRate * note.ms / 1000
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val envelope = exp(-t * 14.0) * minOf(1.0, i / 120.0)   // short attack, then decay
            val v = sin(2 * PI * note.hz * t) * envelope * 0.4
            out += (v * Short.MAX_VALUE).toInt().toShort()
        }
    }
    return out.toShortArray()
}
