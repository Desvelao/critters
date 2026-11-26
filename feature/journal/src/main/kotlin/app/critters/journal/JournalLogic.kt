package app.critters.journal

import app.critters.data.MoodEntry
import app.critters.sim.Mood
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

val Mood.emoji: String
    get() = when (this) {
        Mood.Great -> "😄"
        Mood.Good -> "🙂"
        Mood.Okay -> "😐"
        Mood.Low -> "😕"
        Mood.Rough -> "😣"
    }

data class DayMood(val date: LocalDate, val mood: Mood?)

/** The last seven days ending [today], each with the latest mood logged that day (if any). */
fun weekMoods(entries: List<MoodEntry>, today: LocalDate, zone: ZoneId): List<DayMood> {
    val latestByDay = entries
        .groupBy { it.at.atZone(zone).toLocalDate() }
        .mapValues { (_, list) -> list.maxBy { it.at }.mood }
    return (6 downTo 0).map { back ->
        val d = today.minusDays(back.toLong())
        DayMood(d, latestByDay[d])
    }
}

fun DayOfWeek.shortLabel(locale: java.util.Locale = java.util.Locale.getDefault()): String =
    getDisplayName(java.time.format.TextStyle.SHORT, locale)

/** All gratitude notes, newest first. */
fun gratitudeNotes(entries: List<MoodEntry>): List<String> = entries.mapNotNull { it.note }

/** One random gratitude note, or null when the jar is empty. */
fun pickNote(entries: List<MoodEntry>, random: kotlin.random.Random): String? =
    gratitudeNotes(entries).let { if (it.isEmpty()) null else it[random.nextInt(it.size)] }
