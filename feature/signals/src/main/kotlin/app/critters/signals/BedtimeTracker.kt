package app.critters.signals

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import app.critters.data.PetRepository
import app.critters.sim.PetEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Instant
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

internal object BedtimeKeys {
    val ENABLED = booleanPreferencesKey("bedtime_enabled")
    val MINUTE = intPreferencesKey("bedtime_minute")
    val NIGHT_START = longPreferencesKey("bedtime_night_start")
    val NIGHT_LATE = intPreferencesKey("bedtime_night_late")
    val REPORTED = longPreferencesKey("bedtime_reported")
    const val DEFAULT_MINUTE = 22 * 60 + 30
}

/**
 * Measures how long the app is open during the night window and, the next time it opens after
 * the window ends, tells the pet how the night went. Only this app's own use is measured, and
 * a late night only makes sleep lighter, never a punishment.
 */
@Singleton
class BedtimeTracker @Inject constructor(
    private val store: DataStore<Preferences>,
    private val pets: PetRepository,
    private val clock: Clock,
    private val scope: CoroutineScope,
) : DefaultLifecycleObserver {
    private val lock = Mutex()
    private var foregroundSince: Instant? = null

    override fun onStart(owner: LifecycleOwner) {
        val now = clock.instant()
        foregroundSince = now
        scope.launch { settle(now) }
    }

    override fun onStop(owner: LifecycleOwner) {
        val since = foregroundSince ?: return
        foregroundSince = null
        val now = clock.instant()
        scope.launch { record(since, now) }
    }

    private suspend fun settle(now: Instant) {
        lock.withLock {
        val prefs = store.data.first()
        if (prefs[BedtimeKeys.ENABLED] != true) return@withLock
        val minute = prefs[BedtimeKeys.MINUTE] ?: BedtimeKeys.DEFAULT_MINUTE
        val finished = lastCompletedBedtime(ZonedDateTime.ofInstant(now, clock.zone), minute).toInstant().toEpochMilli()
        val reported = prefs[BedtimeKeys.REPORTED] ?: 0L
        when {
            // First time since enabling: start counting from here, never reward nights before it.
            reported == 0L -> store.edit { it[BedtimeKeys.REPORTED] = finished }
            finished > reported -> {
                val late = if (prefs[BedtimeKeys.NIGHT_START] == finished) prefs[BedtimeKeys.NIGHT_LATE] ?: 0 else 0
                pets.dispatch(PetEvent.BedtimeKept(late, now))
                store.edit { it[BedtimeKeys.REPORTED] = finished }
            }
        }
        }
    }

    private suspend fun record(since: Instant, now: Instant) {
        lock.withLock {
        val prefs = store.data.first()
        if (prefs[BedtimeKeys.ENABLED] != true) return@withLock
        val minute = prefs[BedtimeKeys.MINUTE] ?: BedtimeKeys.DEFAULT_MINUTE
        val bedtime = lastBedtime(ZonedDateTime.ofInstant(now, clock.zone), minute)
        val minutes = lateMinutes(since, now, bedtime)
        if (minutes == 0) return@withLock
        val start = bedtime.toInstant().toEpochMilli()
        store.edit {
            val sameNight = it[BedtimeKeys.NIGHT_START] == start
            it[BedtimeKeys.NIGHT_START] = start
            it[BedtimeKeys.NIGHT_LATE] = (if (sameNight) it[BedtimeKeys.NIGHT_LATE] ?: 0 else 0) + minutes
        }
        }
    }
}
