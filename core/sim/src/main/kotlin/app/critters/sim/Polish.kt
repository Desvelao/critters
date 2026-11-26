package app.critters.sim

import java.time.LocalDate

enum class Season { Spring, Summer, Autumn, Winter }

/** Meteorological seasons by calendar month; [southern] flips them by six months. */
fun seasonOf(date: LocalDate, southern: Boolean = false): Season {
    val month = if (southern) (date.monthValue + 5) % 12 + 1 else date.monthValue
    return when (month) {
        3, 4, 5 -> Season.Spring
        6, 7, 8 -> Season.Summer
        9, 10, 11 -> Season.Autumn
        else -> Season.Winter
    }
}

enum class Sound { Pop, Happy, Hatch, Chime }

/** Plays short sound effects. The real player only makes noise if the user turned sounds on. */
interface SoundEffects {
    fun play(sound: Sound)
}

object NoSound : SoundEffects {
    override fun play(sound: Sound) = Unit
}

/**
 * A critter that can visit a friend's app, shared as plain text such as `CRT1-KERO-ADULT-418`.
 * The last part is a checksum that catches typos; it is not a security feature.
 */
data class VisitCard(val species: Species, val stage: Stage) {
    fun encode(): String {
        val body = "$PREFIX-${species.name.uppercase()}-${stage.name.uppercase()}"
        return "$body-${checksum(body)}"
    }

    companion object {
        private const val PREFIX = "CRT1"

        private fun checksum(body: String): String {
            var h = 7
            body.forEach { h = (h * 31 + it.code) % 997 }
            return h.toString().padStart(3, '0')
        }

        /** Null when the text is not a valid card, or the critter has not hatched yet. */
        fun decode(text: String): VisitCard? {
            val parts = text.trim().uppercase().split("-")
            if (parts.size != 4 || parts[0] != PREFIX) return null
            val body = parts.take(3).joinToString("-")
            if (checksum(body) != parts[3]) return null
            val species = Species.entries.firstOrNull { it.name.uppercase() == parts[1] } ?: return null
            val stage = Stage.entries.firstOrNull { it.name.uppercase() == parts[2] } ?: return null
            if (stage == Stage.Egg) return null
            return VisitCard(species, stage)
        }
    }
}
