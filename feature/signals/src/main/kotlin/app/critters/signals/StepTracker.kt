package app.critters.signals

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import app.critters.data.PetRepository
import app.critters.data.SettingsRepository
import app.critters.sim.PetEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

internal val STEP_BASE = longPreferencesKey("step_base")

/** Drops the stored baseline, so the next read after re-enabling starts counting from there. */
internal suspend fun DataStore<Preferences>.forgetStepBase() {
    if (data.first().contains(STEP_BASE)) edit { it.remove(STEP_BASE) }
}

/**
 * Opt-in step counter. Nothing runs in the background: when the app opens, it reads the phone's
 * since-boot step counter once and tells the pet how many steps were walked since the last read.
 */
@Singleton
class StepTracker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: DataStore<Preferences>,
    private val settings: SettingsRepository,
    private val pets: PetRepository,
    private val clock: Clock,
    private val scope: CoroutineScope,
) : DefaultLifecycleObserver {

    override fun onStart(owner: LifecycleOwner) {
        scope.launch { sync() }
    }

    private suspend fun sync() {
        if (!settings.current().stepsEnabled || !permitted()) {
            // Counting restarts from the next reading, so steps walked while off are never credited.
            store.forgetStepBase()
            return
        }
        val reading = readCounter() ?: return
        val base = store.data.first()[STEP_BASE]
        store.edit { it[STEP_BASE] = reading }
        val steps = stepsDelta(base, reading)
        if (steps > 0) pets.dispatch(PetEvent.StepsWalked(steps, clock.instant()))
    }

    private fun permitted() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

    private suspend fun readCounter(): Long? {
        val manager = context.getSystemService(SensorManager::class.java) ?: return null
        val sensor = manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return null
        return withTimeoutOrNull(3_000) {
            suspendCancellableCoroutine { cont ->
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        manager.unregisterListener(this)
                        if (cont.isActive) cont.resume(event.values[0].toLong())
                    }
                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
                cont.invokeOnCancellation { manager.unregisterListener(listener) }
            }
        }
    }
}
