package app.critters.signals

import java.time.Instant
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class BedtimeTest {
    private fun at(day: Int, hour: Int, min: Int = 0) = ZonedDateTime.of(2026, 3, day, hour, min, 0, 0, ZoneOffset.UTC)
    private val bed = 22 * 60 + 30

    @Test fun `last bedtime is yesterday before the bedtime hour`() {
        assertEquals(at(9, 22, 30), lastBedtime(at(10, 8), bed))
        assertEquals(at(10, 22, 30), lastBedtime(at(10, 23), bed))
    }

    @Test fun `a night is complete eight hours after bedtime`() {
        assertEquals(at(9, 22, 30), lastCompletedBedtime(at(10, 6, 30), bed))
        assertEquals(at(8, 22, 30), lastCompletedBedtime(at(10, 6, 29), bed))
    }

    @Test fun `late minutes are clipped to the night window`() {
        val b = at(9, 22, 30)
        // 22:00-23:00 overlaps 30 minutes of the night.
        assertEquals(30, lateMinutes(at(9, 22).toInstant(), at(9, 23).toInstant(), b))
        // Midday use is not late use.
        assertEquals(0, lateMinutes(at(10, 12).toInstant(), at(10, 13).toInstant(), b))
        // Use after the window ends does not count.
        assertEquals(30, lateMinutes(at(10, 6).toInstant(), at(10, 8).toInstant(), b))
        assertEquals(0, lateMinutes(Instant.EPOCH, Instant.EPOCH, b))
    }

    @Test fun `focus minutes are capped`() {
        val s = at(10, 8).toInstant()
        assertEquals(25, focusMinutes(s, at(10, 8, 25).toInstant()))
        assertEquals(240, focusMinutes(s, at(10, 20).toInstant()))
        assertEquals(0, focusMinutes(s, s.minusSeconds(5)))
    }
}

class StepsAndBridgeTest {
    private val now = Instant.EPOCH

    @Test fun `first reading counts nothing`() = assertEquals(0, stepsDelta(null, 1234))

    @Test fun `steps are the difference`() = assertEquals(800, stepsDelta(1000, 1800))

    @Test fun `a reboot restarts the counter`() = assertEquals(300, stepsDelta(90_000, 300))

    @Test fun `a glitch is capped`() = assertEquals(MAX_STEPS_PER_READ, stepsDelta(0, 10_000_000))

    @Test fun `bridge understands known events`() {
        assertEquals(app.critters.sim.PetEvent.WaterLogged(now), bridgeEvent("water", 1, null, null, now))
        assertEquals(app.critters.sim.PetEvent.FocusCompleted(25, now), bridgeEvent("focus", 25, null, null, now))
        assertEquals(app.critters.sim.PetEvent.MoodLogged(app.critters.sim.Mood.Good, now), bridgeEvent("mood", 1, "good", null, now))
        assertEquals(
            app.critters.sim.PetEvent.TagTapped(app.critters.sim.RoutineId("walk"), now),
            bridgeEvent("routine", 1, null, "walk", now),
        )
        // A routine the user made themselves is accepted too; the tapper checks it is turned on.
        assertEquals(
            app.critters.sim.PetEvent.TagTapped(app.critters.sim.RoutineId("custom_ab12"), now),
            bridgeEvent("routine", 1, null, "custom_ab12", now),
        )
    }

    @Test fun `bridge ignores anything odd`() {
        assertEquals(null, bridgeEvent("explode", 1, null, null, now))
        assertEquals(null, bridgeEvent(null, 1, null, null, now))
        assertEquals(null, bridgeEvent("focus", 0, null, null, now))
        assertEquals(null, bridgeEvent("focus", 99_999, null, null, now))
        assertEquals(null, bridgeEvent("mood", 1, "ecstatic", null, now))
        assertEquals(null, bridgeEvent("routine", 1, null, "../etc", now))
        assertEquals(null, bridgeEvent("routine", 1, null, "Walk", now))
        assertEquals(null, bridgeEvent("routine", 1, null, "a".repeat(41), now))
        assertEquals(null, bridgeEvent("routine", 1, null, null, now))
    }
}
