package app.critters.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PetDao {
    @Query("SELECT * FROM pet WHERE id = 1")
    fun observe(): Flow<PetEntity?>

    @Query("SELECT * FROM pet WHERE id = 1")
    suspend fun get(): PetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pet: PetEntity)
}

@Dao
interface DexDao {
    @Query("SELECT * FROM dex")
    fun observe(): Flow<List<DexEntryEntity>>

    @Query("SELECT * FROM dex")
    suspend fun getAll(): List<DexEntryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: DexEntryEntity)
}

@Dao
interface MoodDao {
    @Insert
    suspend fun insert(entry: MoodEntryEntity)

    @Query("SELECT * FROM mood_entry ORDER BY atMillis")
    suspend fun getAll(): List<MoodEntryEntity>

    @Query("SELECT * FROM mood_entry ORDER BY atMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<MoodEntryEntity>>
}

@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory")
    fun observe(): Flow<List<InventoryEntity>>

    @Query("SELECT * FROM inventory")
    suspend fun getAll(): List<InventoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: InventoryEntity)

    @Query("UPDATE inventory SET placed = :placed WHERE itemId = :id")
    suspend fun setPlaced(id: String, placed: Boolean)
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routine ORDER BY sortOrder, id")
    suspend fun getAll(): List<RoutineEntity>

    @Query("SELECT * FROM routine WHERE id = :id")
    suspend fun get(id: String): RoutineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(routine: RoutineEntity)

    @Query("UPDATE routine SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM routine")
    suspend fun nextOrder(): Int

    @Query("DELETE FROM routine WHERE id = :id AND custom = 1")
    suspend fun deleteCustom(id: String)

    @Insert
    suspend fun insertLog(entry: RoutineLogEntity)

    @Query("SELECT * FROM routine_log ORDER BY atMillis")
    suspend fun getLog(): List<RoutineLogEntity>

    @Query("SELECT * FROM routine_log ORDER BY atMillis DESC, id DESC LIMIT :limit")
    fun observeRecentLog(limit: Int): Flow<List<RoutineLogEntity>>

    @Query("SELECT * FROM routine_log WHERE routineId = :id ORDER BY atMillis DESC, id DESC LIMIT :limit")
    fun observeLogFor(id: String, limit: Int): Flow<List<RoutineLogEntity>>

    @Query("SELECT routineId, MAX(atMillis) AS atMillis FROM routine_log GROUP BY routineId")
    fun observeLastDone(): Flow<List<RoutineLastDone>>

    @Query("DELETE FROM routine_log WHERE routineId = :id")
    suspend fun deleteLogFor(id: String)
}
