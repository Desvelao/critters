package app.critters.data

import app.critters.sim.PetState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class Pets : PetDao {
    val v = MutableStateFlow<PetEntity?>(null)
    override fun observe(): Flow<PetEntity?> = v
    override suspend fun get() = v.value
    override suspend fun upsert(pet: PetEntity) { v.value = pet }
}

internal class Dexes : DexDao {
    val rows = MutableStateFlow<List<DexEntryEntity>>(emptyList())
    override fun observe(): Flow<List<DexEntryEntity>> = rows
    override suspend fun getAll() = rows.value
    override suspend fun insert(entry: DexEntryEntity) {
        if (rows.value.none { it.species == entry.species }) rows.value += entry
    }
}

private class Moods : MoodDao {
    val rows = mutableListOf<MoodEntryEntity>()
    override suspend fun insert(entry: MoodEntryEntity) { rows += entry }
    override suspend fun getAll() = rows.toList()
    override fun observeRecent(limit: Int): Flow<List<MoodEntryEntity>> = MutableStateFlow(rows.toList())
}

internal class Inv : InventoryDao {
    val rows = MutableStateFlow<List<InventoryEntity>>(emptyList())
    override fun observe(): Flow<List<InventoryEntity>> = rows
    override suspend fun getAll() = rows.value
    override suspend fun insert(item: InventoryEntity) { if (rows.value.none { it.itemId == item.itemId }) rows.value += item }
    override suspend fun setPlaced(id: String, placed: Boolean) {
        rows.value = rows.value.map { if (it.itemId == id) it.copy(placed = placed) else it }
    }
}

internal class FakeRoutineDao : RoutineDao {
    val rows = MutableStateFlow<List<RoutineEntity>>(emptyList())
    private val logState = MutableStateFlow<List<RoutineLogEntity>>(emptyList())
    var log: List<RoutineLogEntity>
        get() = logState.value
        set(value) { logState.value = value }
    private var nextId = 100L
    private val newestFirst = compareByDescending<RoutineLogEntity> { it.atMillis }.thenByDescending { it.id }

    override fun observeAll(): Flow<List<RoutineEntity>> = rows
    override suspend fun getAll() = rows.value.sortedBy { it.sortOrder }
    override suspend fun get(id: String) = rows.value.firstOrNull { it.id == id }
    override suspend fun upsert(routine: RoutineEntity) { rows.value = rows.value.filter { it.id != routine.id } + routine }
    override suspend fun setEnabled(id: String, enabled: Boolean) {
        rows.value = rows.value.map { if (it.id == id) it.copy(enabled = enabled) else it }
    }
    override suspend fun nextOrder() = (rows.value.maxOfOrNull { it.sortOrder } ?: -1) + 1
    override suspend fun deleteCustom(id: String) { rows.value = rows.value.filterNot { it.id == id && it.custom } }
    override suspend fun insertLog(entry: RoutineLogEntity) { log = log + entry.copy(id = nextId++) }
    override suspend fun getLog() = log.sortedBy { it.atMillis }
    override fun observeRecentLog(limit: Int): Flow<List<RoutineLogEntity>> =
        logState.map { l -> l.sortedWith(newestFirst).take(limit) }
    override fun observeLogFor(id: String, limit: Int): Flow<List<RoutineLogEntity>> =
        logState.map { l -> l.filter { it.routineId == id }.sortedWith(newestFirst).take(limit) }
    override fun observeLastDone(): Flow<List<RoutineLastDone>> =
        logState.map { l -> l.groupBy { it.routineId }.map { (id, rows) -> RoutineLastDone(id, rows.maxOf { it.atMillis }) } }
    override suspend fun deleteLogFor(id: String) { log = log.filterNot { it.routineId == id } }
}

class BackupTest {
    private fun manager(kind: String, pets: Pets, dex: Dexes, moods: Moods, routines: FakeRoutineDao = FakeRoutineDao()) =
        BackupManager(pets, dex, moods, Inv(), routines, EditionKind(kind), now, Transactor.None)

    private val now = java.time.Clock.fixed(java.time.Instant.ofEpochMilli(1_000_000), java.time.ZoneOffset.UTC)

    private val pet = PetState(coins = 9, careMistakes = 2).toEntity().copy(species = "Kero", stage = "Adult")

    @Test fun `codec round trips`() {
        val b = Backup(
            1, "life", pet.copy(gone = "RanAway"),
            listOf(DexEntryEntity("Kero", 5)),
            listOf(MoodEntryEntity(0, 10, "Good", "walk"), MoodEntryEntity(0, 11, "Low", null)),
        )
        assertEquals(b, BackupCodec.decode(BackupCodec.encode(b)))
    }

    @Test fun `inventory travels in the backup`() {
        val b = Backup(1, "classic", null, emptyList(), emptyList(), listOf(InventoryEntity("decor_plant", true)))
        assertEquals(b, BackupCodec.decode(BackupCodec.encode(b)))
    }

    @Test fun `routines and their history travel in the backup`() {
        val b = Backup(
            1, "life", null, emptyList(), emptyList(), emptyList(),
            listOf(
                RoutineEntity("walk", null, "🚪", enabled = false, custom = false, sortOrder = 2),
                RoutineEntity("custom_ab", "Vitamins", "💊", enabled = true, custom = true, sortOrder = 7),
            ),
            listOf(RoutineLogEntity(0, "walk", 100), RoutineLogEntity(0, "custom_ab", 200)),
        )
        assertEquals(b, BackupCodec.decode(BackupCodec.encode(b)))
    }

    @Test fun `old backups without routines still load`() {
        val old = BackupCodec.encode(Backup(1, "life", null, emptyList(), emptyList()))
        val stripped = org.json.JSONObject(old).apply { remove("routines"); remove("routineLog") }.toString()
        assertEquals(emptyList(), BackupCodec.decode(stripped).routines)
    }

    @Test fun `restoring routines brings back settings and merges history without repeats`() = runTest {
        val src = FakeRoutineDao().also {
            it.rows.value = listOf(
                RoutineEntity("walk", null, "🚪", enabled = false, custom = false, sortOrder = 2),
                RoutineEntity("custom_ab", "Vitamins", "💊", enabled = true, custom = true, sortOrder = 7),
            )
            it.log += RoutineLogEntity(1, "walk", 100)
            it.log += RoutineLogEntity(2, "custom_ab", 200)
        }
        val text = manager("life", Pets().also { it.v.value = pet }, Dexes(), Moods(), src).export()

        val dst = FakeRoutineDao().also {
            it.rows.value = listOf(RoutineEntity("walk", null, "🚪", enabled = true, custom = false, sortOrder = 2))
            it.log += RoutineLogEntity(1, "walk", 100)
        }
        val m = manager("life", Pets(), Dexes(), Moods(), dst)
        m.import(text)
        m.import(text)
        assertEquals(false, dst.rows.value.first { it.id == "walk" }.enabled)
        assertTrue(dst.rows.value.any { it.id == "custom_ab" && it.name == "Vitamins" })
        assertEquals(listOf("walk" to 100L, "custom_ab" to 200L), dst.log.map { it.routineId to it.atMillis })
    }

    @Test fun `routines from a backup are validated`() = runTest {
        fun text(r: RoutineEntity) = BackupCodec.encode(Backup(1, "life", null, emptyList(), emptyList(), emptyList(), listOf(r)))
        val m = manager("life", Pets(), Dexes(), Moods())
        assertFailsWith<BackupFormatException> { m.import(text(RoutineEntity("../etc", null, "🚪", true, false, 0))) }
        assertFailsWith<BackupFormatException> { m.import(text(RoutineEntity("nonsense", null, "🚪", true, false, 0))) }
        assertFailsWith<BackupFormatException> { m.import(text(RoutineEntity("walk", "Renamed", "🚪", true, false, 0))) }
        assertFailsWith<BackupFormatException> { m.import(text(RoutineEntity("walk", null, "🚪", true, true, 0))) }
        assertFailsWith<BackupFormatException> { m.import(text(RoutineEntity("custom_a", " ", "💊", true, true, 0))) }
        // The emoji of a routine the user made must be one real emoji, not text.
        assertFailsWith<BackupFormatException> { m.import(text(RoutineEntity("custom_a", "Vitamins", "hello", true, true, 0))) }
        assertFailsWith<BackupFormatException> { m.import(text(RoutineEntity("custom_a", "Vitamins", "💊💊", true, true, 0))) }
        m.import(text(RoutineEntity("custom_a", "Vitamins", "🦄", true, true, 0)))
    }

    @Test fun `bad files are rejected`() {
        assertFailsWith<BackupFormatException> { BackupCodec.decode("hello") }
        assertFailsWith<BackupFormatException> { BackupCodec.decode("""{"app":"other"}""") }
        assertFailsWith<BackupFormatException> { BackupCodec.decode("""{"app":"critters-backup","version":99}""") }
        assertFailsWith<BackupFormatException> { BackupCodec.decode("""{"app":"critters-backup","version":1}""") }
    }

    @Test fun `same edition restores pet and journal`() = runTest {
        val src = Pets().also { it.v.value = pet }
        val srcDex = Dexes().also { it.rows.value = listOf(DexEntryEntity("Kero", 5)) }
        val srcMoods = Moods().also { it.rows += MoodEntryEntity(1, 10, "Good", null) }
        val text = manager("life", src, srcDex, srcMoods).export()

        val pets = Pets(); val dex = Dexes(); val moods = Moods()
        val summary = manager("life", pets, dex, moods).import(text)
        assertTrue(summary.petRestored)
        assertEquals(1, summary.dexAdded)
        assertEquals(1, summary.moodsAdded)
        // Restoring does not replay the time since the export: the pet resumes from now.
        assertEquals(pet.copy(lastUpdatedMillis = 1_000_000), pets.v.value)
        // Importing twice adds nothing new.
        val again = manager("life", pets, dex, moods).import(text)
        assertEquals(0, again.dexAdded)
        assertEquals(0, again.moodsAdded)
    }

    @Test fun `other edition shares only the dex`() = runTest {
        val src = Pets().also { it.v.value = pet }
        val srcDex = Dexes().also { it.rows.value = listOf(DexEntryEntity("Kero", 5), DexEntryEntity("Nyu", 6)) }
        val text = manager("classic", src, srcDex, Moods()).export()

        val pets = Pets(); val dex = Dexes(); val moods = Moods()
        val summary = manager("life", pets, dex, moods).import(text)
        assertTrue(!summary.petRestored)
        assertNull(pets.v.value)
        assertEquals(2, summary.dexAdded)
        assertEquals(2, dex.rows.value.size)
    }

    @Test fun `unknown species is refused before anything is written`() = runTest {
        val text = BackupCodec.encode(Backup(1, "life", null, listOf(DexEntryEntity("Nope", 1)), emptyList()))
        val dex = Dexes()
        assertFailsWith<BackupFormatException> { manager("life", Pets(), dex, Moods()).import(text) }
        assertTrue(dex.rows.value.isEmpty())
    }
}
