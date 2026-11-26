package app.critters.data

import app.critters.sim.ClassicRules
import app.critters.sim.PetState
import app.critters.sim.Shop
import app.critters.sim.Stage
import app.critters.sim.StageSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class Clk(var now: Instant) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId?) = this
    override fun instant(): Instant = now
}

private class PetsDao : PetDao {
    val s = MutableStateFlow<PetEntity?>(null)
    override fun observe(): Flow<PetEntity?> = s
    override suspend fun get() = s.value
    override suspend fun upsert(pet: PetEntity) { s.value = pet }
}

private class DexDao2 : DexDao {
    override fun observe(): Flow<List<DexEntryEntity>> = MutableStateFlow(emptyList())
    override suspend fun getAll() = emptyList<DexEntryEntity>()
    override suspend fun insert(entry: DexEntryEntity) {}
}

class ShopRepositoryTest {
    private val t0 = Instant.parse("2026-01-01T08:00:00Z")
    private val clock = Clk(t0)
    private val pets = PetsDao()
    private var paused = false
    private val repo = PetRepository(pets, DexDao2(), { ClassicRules(paused = paused) }, clock, Random(1))
    private val inv = Inv()
    private val shop = ShopRepository(inv, repo, clock)

    private fun giveCoins(n: Int) {
        pets.s.value = PetState(stage = Stage.Child, ageMinutes = 4 * StageSchedule.DAY, coins = n, lastUpdated = t0).toEntity()
    }

    @Test fun `buying needs coins and spends them`() = runTest {
        giveCoins(5)
        val plant = Shop.byId("decor_plant")!!
        assertEquals(BuyResult.NotEnoughCoins, shop.buy(plant))
        giveCoins(plant.cost + 10)
        assertEquals(BuyResult.Bought, shop.buy(plant))
        assertEquals(10, pets.s.value!!.coins)
        assertEquals(BuyResult.AlreadyOwned, shop.buy(plant))
        assertEquals(10, pets.s.value!!.coins)
    }

    @Test fun `toggle places and removes with wallpaper exclusive`() = runTest {
        giveCoins(200)
        val a = Shop.byId("wall_sky")!!
        val b = Shop.byId("wall_meadow")!!
        shop.buy(a); shop.buy(b)
        shop.toggle(a)
        shop.toggle(b)
        assertEquals(listOf("wall_meadow"), inv.rows.value.filter { it.placed }.map { it.itemId })
        shop.toggle(b)
        assertTrue(inv.rows.value.none { it.placed })
    }

    @Test fun `vacation freezes the pet while events still count`() = runTest {
        giveCoins(0)
        val before = repo.refresh()
        paused = true
        clock.now = t0 + Duration.ofDays(3)
        val after = repo.refresh()
        assertEquals(before.hunger, after.hunger)
        assertEquals(before.ageMinutes, after.ageMinutes)
        paused = false
        clock.now += Duration.ofHours(2)
        // Time on vacation is not replayed afterwards: only the two hours since it ended count.
        val resumed = repo.refresh()
        assertTrue(resumed.hunger > before.hunger - 0.2f * 130)
    }
}
