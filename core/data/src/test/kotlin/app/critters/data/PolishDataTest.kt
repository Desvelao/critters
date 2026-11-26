package app.critters.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.critters.sim.Sound
import app.critters.sim.Species
import app.critters.sim.Stage
import app.critters.sim.VisitCard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class TestClock(var now: Instant) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId?) = this
    override fun instant(): Instant = now
}

class PolishDataTest {
    @Test fun `every sound is short, audible and never clips`() {
        for (s in Sound.entries) {
            val samples = synth(s)
            assertTrue(samples.size in 1..SAMPLE_RATE, "$s length")
            val peak = samples.maxOf { abs(it.toInt()) }
            assertTrue(peak in 1000..(Short.MAX_VALUE * 0.5).toInt(), "$s peak $peak")
        }
    }

    private fun repo(clock: TestClock, dex: Dexes): VisitRepository {
        val file = File.createTempFile("visit", ".preferences_pb").also { it.delete(); it.deleteOnExit() }
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.Unconfined)) { file }
        return VisitRepository(store, Pets(), dex, clock)
    }

    @Test fun `inviting a friend adds the visitor to the dex and bad codes change nothing`() = runTest {
        val clock = TestClock(Instant.parse("2026-01-01T08:00:00Z"))
        val dex = Dexes()
        val visits = repo(clock, dex)
        assertEquals(InviteResult.Invalid, visits.invite("nonsense"))
        assertTrue(dex.rows.value.isEmpty())

        val result = visits.invite(VisitCard(Species.Nyu, Stage.Adult).encode())
        assertEquals(InviteResult.Invited(VisitCard(Species.Nyu, Stage.Adult), newInDex = true), result)
        assertEquals(listOf("Nyu"), dex.rows.value.map { it.species })
        assertEquals(VisitCard(Species.Nyu, Stage.Adult), visits.visitor.first())
        // Same species again is not new.
        assertEquals(false, (visits.invite(VisitCard(Species.Nyu, Stage.Child).encode()) as InviteResult.Invited).newInDex)
    }

    @Test fun `visitors go home after a day`() = runTest {
        val clock = TestClock(Instant.parse("2026-01-01T08:00:00Z"))
        val visits = repo(clock, Dexes())
        visits.invite(VisitCard(Species.Kero, Stage.Adult).encode())
        clock.now += Duration.ofHours(23)
        visits.expire()
        assertEquals(VisitCard(Species.Kero, Stage.Adult), visits.visitor.first())
        clock.now += Duration.ofHours(2)
        visits.expire()
        assertNull(visits.visitor.first())
    }

    @Test fun `eggs and missing pets have no code to share`() = runTest {
        val clock = TestClock(Instant.EPOCH)
        val dex = Dexes()
        val file = File.createTempFile("visit2", ".preferences_pb").also { it.delete(); it.deleteOnExit() }
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.Unconfined)) { file }
        val pets = Pets()
        val visits = VisitRepository(store, pets, dex, clock)
        assertNull(visits.myCode())
        pets.v.value = app.critters.sim.PetState(species = Species.Pip, stage = Stage.Egg).toEntity()
        assertNull(visits.myCode())
        pets.v.value = app.critters.sim.PetState(species = Species.Pip, stage = Stage.Child).toEntity()
        assertEquals(VisitCard(Species.Pip, Stage.Child).encode(), visits.myCode())
    }
}
