package app.critters.data

import app.critters.sim.ClassicRules
import app.critters.sim.FoodId
import app.critters.sim.PetEvent
import app.critters.sim.PetState
import app.critters.sim.Stage
import app.critters.sim.StageSchedule
import app.critters.sim.Species
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class MutableClock(var now: Instant) : Clock() {
    override fun getZone() = ZoneOffset.UTC
    override fun withZone(zone: java.time.ZoneId?) = this
    override fun instant(): Instant = now
}

private class FakePetDao : PetDao {
    val state = MutableStateFlow<PetEntity?>(null)
    override fun observe(): Flow<PetEntity?> = state
    override suspend fun get() = state.value
    override suspend fun upsert(pet: PetEntity) { state.value = pet }
}

private class FakeDexDao : DexDao {
    val rows = MutableStateFlow<List<DexEntryEntity>>(emptyList())
    override fun observe(): Flow<List<DexEntryEntity>> = rows
    override suspend fun getAll() = rows.value
    override suspend fun insert(entry: DexEntryEntity) {
        if (rows.value.none { it.species == entry.species }) rows.value = rows.value + entry
    }
}

class PetRepositoryTest {
    private val t0 = Instant.parse("2026-01-01T08:00:00Z")
    private val clock = MutableClock(t0)
    private val pets = FakePetDao()
    private val dex = FakeDexDao()
    private val repo = PetRepository(pets, dex, { ClassicRules() }, clock, kotlin.random.Random(7))

    @Test fun `mapper round trips every field`() {
        val s = PetState(
            species = Species.Kero, stage = Stage.Adult, hunger = 12f, ageMinutes = 99, sick = true, poop = 2,
            coins = 7, balancedDays = 3, lastUpdated = t0,
        )
        assertEquals(s, s.toEntity().toState())
    }

    @Test fun `first refresh creates an egg`() = runTest {
        val s = repo.refresh()
        assertEquals(Stage.Egg, s.stage)
        assertEquals(s, pets.state.value?.toState())
    }

    @Test fun `reopening replays elapsed time`() = runTest {
        repo.refresh()
        clock.now = t0 + Duration.ofMinutes(StageSchedule.DAY + 600)
        val s = repo.refresh()
        assertEquals(Stage.Baby, s.stage)
        assertTrue(s.hunger < 80f)
        assertEquals(setOf(pets.state.value!!.species), dex.rows.value.map { it.species }.toSet())
    }

    @Test fun `dispatch applies the event after catching up`() = runTest {
        repo.refresh()
        clock.now = t0 + Duration.ofMinutes(StageSchedule.DAY + 100)
        val before = repo.refresh()
        val fed = repo.dispatch(PetEvent.Fed(FoodId("rice"), clock.now))
        assertTrue(fed.hunger > before.hunger)
    }

    @Test fun `new pet resets to an egg but keeps the dex`() = runTest {
        repo.refresh()
        clock.now = t0 + Duration.ofMinutes(StageSchedule.DAY + 1)
        repo.refresh()
        val egg = repo.newPet()
        assertEquals(Stage.Egg, egg.stage)
        assertEquals(1, dex.rows.value.size)
    }

    @Test fun `new eggs hatch as a starter species`() = runTest {
        repeat(20) {
            val egg = repo.newPet()
            assertTrue(egg.species in app.critters.sim.SpeciesInfo.starters)
        }
    }

    @Test fun `dnd window wraps midnight`() {
        assertTrue(inDnd(23 * 60, 22 * 60, 7 * 60))
        assertTrue(inDnd(60, 22 * 60, 7 * 60))
        assertTrue(!inDnd(12 * 60, 22 * 60, 7 * 60))
        assertTrue(inDnd(9 * 60, 8 * 60, 10 * 60))
    }
}
