package app.critters.data

import app.critters.sim.PetEvent
import app.critters.sim.Shop
import app.critters.sim.ShopItem
import app.critters.sim.placeItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

data class Owned(val item: ShopItem, val placed: Boolean)

sealed interface BuyResult {
    data object Bought : BuyResult
    data object NotEnoughCoins : BuyResult
    data object AlreadyOwned : BuyResult
}

@Singleton
class ShopRepository @Inject constructor(
    private val inventory: InventoryDao,
    private val pets: PetRepository,
    private val clock: Clock,
) {
    private val lock = Mutex()

    val owned: Flow<List<Owned>> = inventory.observe().map { rows ->
        rows.mapNotNull { r -> Shop.byId(r.itemId)?.let { Owned(it, r.placed) } }
    }

    /** What is on display in the room right now. */
    val placed: Flow<List<ShopItem>> = owned.map { list -> list.filter { it.placed }.map { it.item } }

    suspend fun buy(item: ShopItem): BuyResult = lock.withLock {
        if (inventory.getAll().any { it.itemId == item.id }) return BuyResult.AlreadyOwned
        val state = pets.refresh()
        if (state.coins < item.cost) return BuyResult.NotEnoughCoins
        pets.dispatch(PetEvent.Spent(item.cost, clock.instant()))
        inventory.insert(InventoryEntity(item.id, placed = false))
        BuyResult.Bought
    }

    /** Puts an owned item on display (making room if needed), or takes it down if already shown. */
    suspend fun toggle(item: ShopItem) = lock.withLock {
        val rows = inventory.getAll()
        val row = rows.firstOrNull { it.itemId == item.id } ?: return
        val placed = rows.filter { it.placed }.map { it.itemId }.toSet()
        val next = if (row.placed) placed - item.id else placeItem(placed, item)
        rows.forEach { r -> if ((r.itemId in next) != r.placed) inventory.setPlaced(r.itemId, r.itemId in next) }
    }
}
