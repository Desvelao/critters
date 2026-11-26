package app.critters.data

import app.critters.sim.RoutineId
import app.critters.sim.Routines
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/** A routine the user can do. [name] is null for presets: the app shows their translated name. */
data class Routine(val id: RoutineId, val name: String?, val emoji: String, val enabled: Boolean, val custom: Boolean)

data class RoutineLogEntry(val routine: RoutineId, val at: Instant)

/** Longest name a custom routine may have, and the most custom routines the user can keep. */
const val ROUTINE_NAME_MAX = 40
const val CUSTOM_ROUTINES_MAX = 20

/** Ids come from tags and other apps, so only plain lowercase words are ever accepted. */
private val ROUTINE_ID = Regex("[a-z0-9_]{1,40}")
fun isValidRoutineId(id: String?): Boolean = id != null && ROUTINE_ID.matches(id)

/** The user's routines and when each was done. */
@Singleton
class RoutineRepository @Inject constructor(
    private val dao: RoutineDao,
    private val clock: Clock,
    private val random: Random,
) {
    val all: Flow<List<Routine>> = dao.observeAll().map { rows -> rows.map { it.toRoutine() } }
    val enabled: Flow<List<Routine>> = all.map { list -> list.filter { it.enabled } }

    /** The newest time each routine was done; routines never done are absent. */
    val lastDone: Flow<Map<RoutineId, Instant>> = dao.observeLastDone().map { rows ->
        rows.associate { RoutineId(it.routineId) to Instant.ofEpochMilli(it.atMillis) }
    }

    fun history(routine: RoutineId, limit: Int = 200): Flow<List<RoutineLogEntry>> =
        dao.observeLogFor(routine.id, limit).map { rows -> rows.map { it.toEntry() } }

    fun recent(limit: Int = 200): Flow<List<RoutineLogEntry>> =
        dao.observeRecentLog(limit).map { rows -> rows.map { it.toEntry() } }

    suspend fun get(routine: RoutineId): Routine? = dao.get(routine.id)?.toRoutine()

    suspend fun isEnabled(routine: RoutineId): Boolean = dao.get(routine.id)?.enabled == true

    suspend fun setEnabled(routine: RoutineId, on: Boolean) = dao.setEnabled(routine.id, on)

    /** Adds a routine with the user's own name and emoji; returns null if either is invalid or the limit is reached. */
    suspend fun addCustom(name: String, emoji: String): Routine? {
        val clean = name.trim().take(ROUTINE_NAME_MAX)
        val icon = normalizedEmoji(emoji)
        if (clean.isBlank() || !isSingleEmoji(icon)) return null
        if (dao.getAll().count { it.custom } >= CUSTOM_ROUTINES_MAX) return null
        val row = RoutineEntity(
            id = Routines.CUSTOM_PREFIX + random.nextLong().toULong().toString(16),
            name = clean,
            emoji = icon,
            enabled = true,
            custom = true,
            sortOrder = dao.nextOrder(),
        )
        dao.upsert(row)
        return row.toRoutine()
    }

    /** Removes a custom routine and its history. Presets cannot be deleted, only turned off. */
    suspend fun deleteCustom(routine: RoutineId) {
        if (dao.get(routine.id)?.custom != true) return
        dao.deleteCustom(routine.id)
        dao.deleteLogFor(routine.id)
    }

    suspend fun log(routine: RoutineId, at: Instant = clock.instant()) {
        dao.insertLog(RoutineLogEntity(routineId = routine.id, atMillis = at.toEpochMilli()))
    }

    private fun RoutineEntity.toRoutine() = Routine(RoutineId(id), name, emoji, enabled, custom)
    private fun RoutineLogEntity.toEntry() = RoutineLogEntry(RoutineId(routineId), Instant.ofEpochMilli(atMillis))
}
