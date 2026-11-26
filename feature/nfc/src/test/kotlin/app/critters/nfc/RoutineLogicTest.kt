package app.critters.nfc

import app.critters.sim.RoutineId
import app.critters.sim.Routines
import kotlin.test.Test
import kotlin.test.assertEquals
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoutineLogicTest {
    @Test fun `every routine round trips through its tag text`() {
        Routines.all.forEach { assertEquals(it, routineFromUri(routineUri(it))) }
    }

    @Test fun `foreign or unknown tags are ignored`() {
        assertNull(routineFromUri(null))
        assertNull(routineFromUri("https://example.com/r/walk"))
        assertNull(routineFromUri("petroutine://r/launch-missiles"))
        assertNull(routineFromUri(routineUri(RoutineId("walk")) + "/extra"))
    }

    @Test fun `a user routine round trips and malformed ids are rejected`() {
        assertEquals(RoutineId("custom_1f2e"), routineFromUri(routineUri(RoutineId("custom_1f2e"))))
        assertNull(routineFromUri("petroutine://r/"))
        assertNull(routineFromUri("petroutine://r/Walk"))
        assertNull(routineFromUri("petroutine://r/" + "a".repeat(41)))
    }

    @Test fun `days are compared in the user's time zone`() {
        val now = Instant.parse("2026-03-10T00:30:00Z")
        assertEquals(DayRelation.Today, dayRelation(Instant.parse("2026-03-10T00:05:00Z"), now, ZoneOffset.UTC))
        assertEquals(DayRelation.Yesterday, dayRelation(Instant.parse("2026-03-09T23:59:00Z"), now, ZoneOffset.UTC))
        assertEquals(DayRelation.Earlier, dayRelation(Instant.parse("2026-03-07T12:00:00Z"), now, ZoneOffset.UTC))
        // The same instants fall on different days two hours west of UTC.
        val west = ZoneOffset.ofHours(-2)
        assertEquals(DayRelation.Today, dayRelation(Instant.parse("2026-03-09T23:59:00Z"), now, west))
    }

    @Test fun `cooldown blocks quick repeats`() {
        val t = 1_000_000_000L
        assertTrue(cooldownPassed(null, t))
        assertTrue(!cooldownPassed(t, t + 60_000))
        assertTrue(cooldownPassed(t, t + ROUTINE_COOLDOWN_MS))
        // A clock set back must not lock the routine out for hours.
        assertTrue(cooldownPassed(t, t - 5_000))
    }
}
