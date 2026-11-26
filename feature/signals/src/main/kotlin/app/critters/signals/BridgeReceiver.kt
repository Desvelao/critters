package app.critters.signals

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.critters.data.PetRepository
import app.critters.data.SettingsRepository
import app.critters.nfc.RoutineTapper
import app.critters.sim.PetEvent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.Clock

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BridgeEntryPoint {
    fun pets(): PetRepository
    fun settings(): SettingsRepository
    fun clock(): Clock
    fun routines(): RoutineTapper
    fun scope(): CoroutineScope
}

/**
 * Receives `<app id>.action.EVENT` broadcasts from other apps (a habit tracker, for example),
 * with extras `type` (water, focus, mood, breathe, steps, routine) and, depending on the type,
 * `value`, `mood` or `routine`. Off by default; the user turns it on in Settings.
 */
class BridgeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "${context.packageName}.action.EVENT") return
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, BridgeEntryPoint::class.java)
        val pending = goAsync()
        ep.scope().launch {
            try {
                if (!ep.settings().current().bridgeEnabled) return@launch
                val event = bridgeEvent(
                    type = intent.getStringExtra("type"),
                    value = intent.getIntExtra("value", 1),
                    mood = intent.getStringExtra("mood"),
                    routine = intent.getStringExtra("routine"),
                    at = ep.clock().instant(),
                ) ?: return@launch
                // A routine counts at most once per cooldown, whether it came from a tag, the button or here.
                if (event is PetEvent.TagTapped) ep.routines().tap(event.routine) else ep.pets().dispatch(event)
            } finally {
                pending.finish()
            }
        }
    }
}
