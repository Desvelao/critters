package app.critters.nfc

import android.content.Context
import android.content.Intent
import android.widget.Toast
import android.nfc.NfcAdapter
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import app.critters.data.IntentHandler
import app.critters.data.PetRepository
import app.critters.data.RoutineRepository
import app.critters.sim.PetEvent
import app.critters.sim.RoutineId
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.flow.first
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

enum class TapResult {
    Counted,

    /** The same routine was done very recently. */
    Recent,

    /** The routine is unknown or the user turned it off. */
    Off,
}

/**
 * Counts a routine for the pet, at most once per cooldown, and records when it was done.
 * Used by tags, the manual button and the bridge, so this is the one place that checks the routine is turned on.
 */
@Singleton
class RoutineTapper @Inject constructor(
    private val store: DataStore<Preferences>,
    private val pets: PetRepository,
    private val routines: RoutineRepository,
    private val clock: Clock,
) {
    suspend fun tap(routine: RoutineId): TapResult {
        if (!routines.isEnabled(routine)) return TapResult.Off
        val key = longPreferencesKey("routine_last_" + routine.id)
        val now = clock.millis()
        if (!cooldownPassed(store.data.first()[key], now)) return TapResult.Recent
        store.edit { it[key] = now }
        pets.dispatch(PetEvent.TagTapped(routine, clock.instant()))
        routines.log(routine, clock.instant())
        return TapResult.Counted
    }
}

/** Handles the launch caused by tapping a paired tag. */
@Singleton
class NfcIntentHandler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tapper: RoutineTapper,
    private val routines: RoutineRepository,
) : IntentHandler {
    override suspend fun handle(intent: Intent): Boolean {
        if (intent.action != NfcAdapter.ACTION_NDEF_DISCOVERED) return false
        val routine = routineFromUri(intent.dataString) ?: return false
        val result = tapper.tap(routine)
        // The tag opens the app from anywhere, so say whether the tap counted.
        val name = routines.get(routine)?.let { context.routineName(it) } ?: routine.id
        val message = context.getString(
            when (result) {
                TapResult.Counted -> R.string.routine_counted
                TapResult.Recent -> R.string.routine_recent
                TapResult.Off -> R.string.routine_off
            },
            name,
        )
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        return true
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class NfcModule {
    @Binds @IntoSet
    abstract fun handler(handler: NfcIntentHandler): IntentHandler
}
