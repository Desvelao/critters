package app.critters.data

import app.critters.sim.RoutineId
import app.critters.sim.Routines
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class RoutineTestClock(var now: Instant) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId?) = this
    override fun instant(): Instant = now
}

class RoutineRepositoryTest {
    private val t0 = Instant.parse("2026-03-10T08:00:00Z")
    private val clock = RoutineTestClock(t0)
    private val dao = FakeRoutineDao().also { d ->
        d.rows.value = Routines.presets.mapIndexed { i, p ->
            RoutineEntity(p.id.id, null, p.emoji, p.enabledByDefault, custom = false, sortOrder = i)
        }
    }
    private val repo = RoutineRepository(dao, clock, Random(7))

    @Test fun `only the original four start enabled`() = runTest {
        assertEquals(listOf("breakfast", "brush", "walk", "plants"), repo.enabled.first().map { it.id.id })
        assertEquals(Routines.presets.size, repo.all.first().size)
    }

    @Test fun `turning a routine on or off changes what is enabled`() = runTest {
        repo.setEnabled(Routines.read, true)
        repo.setEnabled(Routines.walk, false)
        assertTrue(repo.isEnabled(Routines.read))
        assertFalse(repo.isEnabled(Routines.walk))
        assertFalse(repo.isEnabled(RoutineId("nonsense")))
    }

    @Test fun `a custom routine is added enabled with a safe id and trimmed name`() = runTest {
        val r = assertNotNull(repo.addCustom("  Vitamins  ", "💊"))
        assertEquals("Vitamins", r.name)
        assertTrue(r.custom && r.enabled)
        assertTrue(Routines.isCustom(r.id))
        assertTrue(isValidRoutineId(r.id.id))
        assertTrue(r in repo.enabled.first())
    }

    @Test fun `any single emoji the user types is accepted and tidied up`() = runTest {
        assertEquals("🦄", assertNotNull(repo.addCustom("Unicorn", " 🦄 ")).emoji)
        assertEquals("🇪🇸", assertNotNull(repo.addCustom("Spanish", "🇪🇸")).emoji)
        assertEquals("👨‍👩‍👧", assertNotNull(repo.addCustom("Family time", "👨‍👩‍👧")).emoji)
    }

    @Test fun `text or several emoji are refused as the icon`() = runTest {
        assertNull(repo.addCustom("Vitamins", "ab"))
        assertNull(repo.addCustom("Vitamins", "v"))
        assertNull(repo.addCustom("Vitamins", "💊💊"))
        assertNull(repo.addCustom("Vitamins", "💊 pill"))
        assertEquals(Routines.presets.size, repo.all.first().size)
    }

    @Test fun `blank names are refused and names are capped`() = runTest {
        assertNull(repo.addCustom("   ", "💊"))
        assertNull(repo.addCustom("Vitamins", " "))
        assertEquals(ROUTINE_NAME_MAX, assertNotNull(repo.addCustom("x".repeat(100), "💊")).name!!.length)
    }

    @Test fun `the number of custom routines is limited`() = runTest {
        repeat(CUSTOM_ROUTINES_MAX) { assertNotNull(repo.addCustom("r$it", "💊")) }
        assertNull(repo.addCustom("one too many", "💊"))
    }

    @Test fun `only custom routines can be deleted, and their history goes with them`() = runTest {
        val r = assertNotNull(repo.addCustom("Vitamins", "💊"))
        repo.log(r.id, t0)
        repo.log(Routines.walk, t0)
        repo.deleteCustom(Routines.walk)
        repo.deleteCustom(r.id)
        assertEquals(null, repo.get(r.id))
        assertNotNull(repo.get(Routines.walk))
        assertEquals(emptyList(), repo.history(r.id).first())
        assertEquals(1, repo.history(Routines.walk).first().size)
    }

    @Test fun `history is newest first and last done is the newest time`() = runTest {
        repo.log(Routines.walk, t0)
        repo.log(Routines.walk, t0.plusSeconds(3600))
        repo.log(Routines.brushTeeth, t0.plusSeconds(60))
        assertEquals(listOf(t0.plusSeconds(3600), t0), repo.history(Routines.walk).first().map { it.at })
        assertEquals(
            listOf(Routines.walk, Routines.brushTeeth, Routines.walk),
            repo.recent().first().map { it.routine },
        )
        val last = repo.lastDone.first()
        assertEquals(t0.plusSeconds(3600), last[Routines.walk])
        assertEquals(t0.plusSeconds(60), last[Routines.brushTeeth])
        assertNull(last[Routines.read])
    }

    @Test fun `logging uses the clock by default`() = runTest {
        clock.now = t0.plusSeconds(5)
        repo.log(Routines.plants)
        assertEquals(t0.plusSeconds(5), repo.history(Routines.plants).first().single().at)
    }
}
