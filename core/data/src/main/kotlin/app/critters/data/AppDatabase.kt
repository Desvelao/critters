package app.critters.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** 1 -> 2: adds the shop inventory. Existing pets, Dex and journal are untouched. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(CREATE_INVENTORY_V2)
    }
}

internal const val CREATE_INVENTORY_V2 =
    "CREATE TABLE IF NOT EXISTS `inventory` (`itemId` TEXT NOT NULL, `placed` INTEGER NOT NULL, PRIMARY KEY(`itemId`))"

/** 2 -> 3: adds configurable routines and their completion log; the four original routines stay enabled. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(CREATE_ROUTINE_V3)
        db.execSQL(CREATE_ROUTINE_LOG_V3)
        db.execSQL(CREATE_ROUTINE_LOG_INDEX_V3)
        seedRoutines(db)
    }
}

internal const val CREATE_ROUTINE_V3 =
    "CREATE TABLE IF NOT EXISTS `routine` (`id` TEXT NOT NULL, `name` TEXT, `emoji` TEXT NOT NULL, " +
        "`enabled` INTEGER NOT NULL, `custom` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, PRIMARY KEY(`id`))"
internal const val CREATE_ROUTINE_LOG_V3 =
    "CREATE TABLE IF NOT EXISTS `routine_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`routineId` TEXT NOT NULL, `atMillis` INTEGER NOT NULL)"
internal const val CREATE_ROUTINE_LOG_INDEX_V3 =
    "CREATE INDEX IF NOT EXISTS `index_routine_log_routineId` ON `routine_log` (`routineId`)"

/** 3 -> 4: remembers when water and mood last earned a reward, so those habits have a cooldown. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(ADD_LAST_WATER_V4)
        db.execSQL(ADD_LAST_MOOD_V4)
    }
}

internal const val ADD_LAST_WATER_V4 = "ALTER TABLE `pet` ADD COLUMN `lastWaterMillis` INTEGER NOT NULL DEFAULT 0"
internal const val ADD_LAST_MOOD_V4 = "ALTER TABLE `pet` ADD COLUMN `lastMoodMillis` INTEGER NOT NULL DEFAULT 0"

/**
 * The routines present at version 3, written out literally so the migration never changes when the preset list
 * does: (id, emoji, enabled). Later presets are added by a later migration.
 */
private val SEED_V3 = listOf(
    Triple("breakfast", "🥣", 1), Triple("brush", "🪥", 1), Triple("walk", "🚪", 1), Triple("plants", "🪴", 1),
    Triple("stretch", "🧘", 0), Triple("read", "📖", 0), Triple("tidy", "🧹", 0),
)

/** Used by the 2 -> 3 migration and by a brand-new database. */
internal fun seedRoutines(db: SupportSQLiteDatabase) {
    SEED_V3.forEachIndexed { order, (id, emoji, enabled) ->
        db.execSQL(
            "INSERT OR IGNORE INTO `routine` (`id`, `name`, `emoji`, `enabled`, `custom`, `sortOrder`) " +
                "VALUES ('$id', NULL, '$emoji', $enabled, 0, $order)",
        )
    }
}

/**
 * Version 4. Any schema change needs a version bump and a real Migration (never destructive);
 * the exported schema in core/data/schemas is committed.
 */
@Database(
    entities = [
        PetEntity::class, DexEntryEntity::class, MoodEntryEntity::class, InventoryEntity::class,
        RoutineEntity::class, RoutineLogEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun petDao(): PetDao
    abstract fun dexDao(): DexDao
    abstract fun moodDao(): MoodDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun routineDao(): RoutineDao
}
