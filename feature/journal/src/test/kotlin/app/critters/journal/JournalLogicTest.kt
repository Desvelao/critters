package app.critters.journal

import app.critters.data.MoodEntry
import app.critters.sim.Mood
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JournalLogicTest {
    private val today = LocalDate.of(2026, 3, 10)

    @Test fun `week has seven days ending today with the latest mood per day`() {
        val entries = listOf(
            MoodEntry(Instant.parse("2026-03-10T08:00:00Z"), Mood.Low, null),
            MoodEntry(Instant.parse("2026-03-10T20:00:00Z"), Mood.Great, "walk"),
            MoodEntry(Instant.parse("2026-03-06T09:00:00Z"), Mood.Okay, null),
            MoodEntry(Instant.parse("2026-02-01T09:00:00Z"), Mood.Rough, null),
        )
        val week = weekMoods(entries, today, ZoneOffset.UTC)
        assertEquals(7, week.size)
        assertEquals(today, week.last().date)
        assertEquals(Mood.Great, week.last().mood)
        assertEquals(Mood.Okay, week.first { it.date == LocalDate.of(2026, 3, 6) }.mood)
        assertNull(week.first().mood)
    }

    @Test fun `an earlier week ends seven days back and shows that week's moods`() {
        val today = LocalDate.of(2026, 3, 8)
        val entries = listOf(MoodEntry(Instant.parse("2026-02-27T09:00:00Z"), Mood.Low, null))
        val past = weekMoods(entries, today.minusWeeks(1), ZoneOffset.UTC)
        assertEquals(LocalDate.of(2026, 3, 1), past.last().date)
        assertEquals(Mood.Low, past.first { it.date == LocalDate.of(2026, 2, 27) }.mood)
        assertNull(weekMoods(entries, today, ZoneOffset.UTC).firstOrNull { it.mood != null })
    }
}

class GratitudeJarTest {
    private fun e(note: String?) = MoodEntry(Instant.EPOCH, Mood.Good, note)

    @Test fun `only entries with notes are in the jar`() {
        assertEquals(listOf("a", "b"), gratitudeNotes(listOf(e("a"), e(null), e("b"))))
    }

    @Test fun `empty jar gives nothing and a pick is always one of the notes`() {
        assertNull(pickNote(listOf(e(null)), kotlin.random.Random(1)))
        val notes = listOf(e("a"), e("b"), e("c"))
        repeat(20) { assertEquals(true, pickNote(notes, kotlin.random.Random(it)) in listOf("a", "b", "c")) }
    }
}
