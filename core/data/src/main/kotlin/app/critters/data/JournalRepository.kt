package app.critters.data

import app.critters.sim.Mood
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

data class MoodEntry(val at: Instant, val mood: Mood, val note: String?)

@Singleton
class JournalRepository @Inject constructor(private val dao: MoodDao, private val clock: Clock) {
    fun recent(limit: Int = 1000): Flow<List<MoodEntry>> = dao.observeRecent(limit).map { rows ->
        rows.map { MoodEntry(Instant.ofEpochMilli(it.atMillis), Mood.valueOf(it.mood), it.note) }
    }

    suspend fun add(mood: Mood, note: String?) {
        dao.insert(MoodEntryEntity(atMillis = clock.millis(), mood = mood.name, note = note?.trim()?.ifBlank { null }))
    }
}
