package app.critters.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** The single living pet (always id 1). Enums are stored by name; time as epoch milliseconds. */
@Entity(tableName = "pet")
data class PetEntity(
    @PrimaryKey val id: Int = 1,
    val species: String,
    val stage: String,
    val hunger: Float,
    val happiness: Float,
    val energy: Float,
    val hygiene: Float,
    val health: Float,
    val ageMinutes: Long,
    val weight: Int,
    val asleep: Boolean,
    val sick: Boolean,
    val poop: Int,
    val careMistakes: Int,
    val neglecting: Boolean,
    val gone: String?,
    val coins: Int,
    val playCount: Int,
    val restMinutes: Int,
    val focusMinutes: Int,
    val waterCount: Int,
    val steadyNights: Int,
    val balancedDays: Int,
    val todayWater: Int,
    val todayFocus: Int,
    val todayMood: Int,
    val lastUpdatedMillis: Long,
    // Added in schema 4 (cooldowns for water and mood rewards); 0 = never.
    @ColumnInfo(defaultValue = "0") val lastWaterMillis: Long = 0,
    @ColumnInfo(defaultValue = "0") val lastMoodMillis: Long = 0,
)

@Entity(tableName = "dex")
data class DexEntryEntity(
    @PrimaryKey val species: String,
    val discoveredAtMillis: Long,
)

/** A mood check-in with an optional gratitude note. */
@Entity(tableName = "mood_entry")
data class MoodEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val atMillis: Long,
    val mood: String,
    val note: String?,
)

/** An item the player owns; [placed] means it is currently shown in the room. */
@Entity(tableName = "inventory")
data class InventoryEntity(
    @PrimaryKey val itemId: String,
    val placed: Boolean,
)

/**
 * A Life routine the user can see. Presets have a null [name] (the app shows a translated one);
 * custom routines carry the name the user typed.
 */
@Entity(tableName = "routine")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val name: String?,
    val emoji: String,
    val enabled: Boolean,
    val custom: Boolean,
    val sortOrder: Int,
)

/** One time a routine was done. */
@Entity(tableName = "routine_log", indices = [Index("routineId")])
data class RoutineLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: String,
    val atMillis: Long,
)

/** The newest completion of one routine. */
data class RoutineLastDone(val routineId: String, val atMillis: Long)
