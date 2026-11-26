package app.critters.notify

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PomodoroTest {
    private val start = Instant.parse("2026-01-01T10:00:00Z")
    private fun at(minutes: Long, seconds: Long = 0) = pomodoroAt(start, start.plusSeconds(minutes * 60 + seconds))

    @Test
    fun `starts in the first focus round`() {
        val p = at(0)
        assertEquals(PomodoroPhase.Focus, p.phase)
        assertEquals(1, p.round)
        assertEquals(0, p.completedRounds)
        assertEquals(Duration.ofMinutes(25), p.remaining)
    }

    @Test
    fun `counts down inside a phase`() {
        val p = at(10, 30)
        assertEquals(PomodoroPhase.Focus, p.phase)
        assertEquals(Duration.ofSeconds(14 * 60 + 30), p.remaining)
    }

    @Test
    fun `short break after the first round`() {
        val p = at(25)
        assertEquals(PomodoroPhase.Break, p.phase)
        assertEquals(1, p.completedRounds)
        assertEquals(Duration.ofMinutes(5), p.remaining)
        assertEquals(PomodoroPhase.Focus, at(30).phase)
        assertEquals(2, at(30).round)
    }

    @Test
    fun `just before a boundary is still the old phase`() {
        val p = at(24, 59)
        assertEquals(PomodoroPhase.Focus, p.phase)
        assertEquals(0, p.completedRounds)
    }

    @Test
    fun `long break after the fourth round`() {
        // 4 x 25 focus + 3 x 5 break = 115 min before the long break.
        val p = at(115)
        assertEquals(PomodoroPhase.LongBreak, p.phase)
        assertEquals(4, p.round)
        assertEquals(4, p.completedRounds)
        assertEquals(Duration.ofMinutes(15), p.remaining)
    }

    @Test
    fun `cycle repeats after the long break`() {
        val p = at(130)
        assertEquals(PomodoroPhase.Focus, p.phase)
        assertEquals(1, p.round)
        assertEquals(4, p.completedRounds)
        assertEquals(5, at(130 + 25).completedRounds)
    }

    @Test
    fun `finishes at the time cap`() {
        assertFalse(at(239).finished)
        val p = at(10_000)
        assertTrue(p.finished)
        assertEquals(at(240).completedRounds, p.completedRounds)
    }

    @Test
    fun `a clock before the start counts as zero`() {
        val p = pomodoroAt(start, start.minusSeconds(60))
        assertEquals(0, p.completedRounds)
        assertEquals(PomodoroPhase.Focus, p.phase)
    }

    @Test
    fun `custom plan changes the boundaries`() {
        val plan = PomodoroPlan(focus = 10, shortBreak = 2, longBreak = 4, rounds = 2)
        val p = pomodoroAt(start, start.plusSeconds(12 * 60), plan)
        assertEquals(PomodoroPhase.Focus, p.phase)
        assertEquals(2, p.round)
        assertEquals(1, p.completedRounds)
        val long = pomodoroAt(start, start.plusSeconds(22 * 60), plan)
        assertEquals(PomodoroPhase.LongBreak, long.phase)
        assertEquals(Duration.ofMinutes(4), long.remaining)
    }

    @Test
    fun `sanitized clamps out of range values`() {
        val plan = PomodoroPlan(focus = 0, shortBreak = 99, longBreak = -3, rounds = 100).sanitized()
        assertEquals(PomodoroPlan(5, 30, 5, 8), plan)
        assertEquals(PomodoroPlan(), PomodoroPlan().sanitized())
    }

    @Test
    fun `time cap grows with long plans but stays 240 for the default`() {
        assertEquals(240, PomodoroPlan().maxMinutes)
        assertTrue(PomodoroPlan(90, 30, 60, 8).maxMinutes > 240)
    }
}
