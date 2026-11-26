package app.critters.data

import app.critters.sim.PetEvent
import app.critters.sim.PetState
import app.critters.sim.RuleSet
import app.critters.sim.Stage
import app.critters.sim.simulate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Duration
import app.critters.sim.SpeciesInfo
import kotlin.random.Random
import javax.inject.Inject
import javax.inject.Singleton

/** The flavor decides which rules are live (Classic's depend on a setting, so this is suspend). */
fun interface RuleSetProvider {
    suspend fun current(): RuleSet
}

/**
 * Owns the pet. The app never runs in the background: every read or event first replays the time
 * elapsed since `lastUpdated` through [simulate], then saves.
 */
@Singleton
class PetRepository @Inject constructor(
    private val petDao: PetDao,
    private val dexDao: DexDao,
    private val rules: RuleSetProvider,
    private val clock: Clock,
    private val random: Random,
) {
    private val lock = Mutex()

    val pet: Flow<PetState?> = petDao.observe().map { it?.toState() }
    val discovered: Flow<Set<String>> = dexDao.observe().map { list -> list.map { it.species }.toSet() }

    /** Catches the pet up to now (creating a fresh egg on first launch). */
    suspend fun refresh(): PetState = update(emptyList())

    suspend fun dispatch(event: PetEvent): PetState = update(listOf(event))

    /** Starts over with a new egg (after a pet is gone). The Dex is kept. */
    suspend fun newPet(): PetState = lock.withLock {
        freshEgg(clock.instant()).also { petDao.upsert(it.toEntity()) }
    }

    private fun freshEgg(now: java.time.Instant) =
        PetState(species = SpeciesInfo.starters.random(random), lastUpdated = now)

    private suspend fun update(events: List<PetEvent>): PetState = lock.withLock {
        val now = clock.instant()
        val current = petDao.get()?.toState() ?: freshEgg(now)
        val active = rules.current()
        // On vacation the clock still moves, but the pet does not change.
        val from = if (active.paused) current.copy(lastUpdated = now) else current
        val elapsed = Duration.between(from.lastUpdated, now)
        val next = simulate(from, elapsed, active, events)
        petDao.upsert(next.toEntity())
        if (next.stage != Stage.Egg) {
            dexDao.insert(DexEntryEntity(next.species.name, now.toEpochMilli()))
        }
        next
    }
}
