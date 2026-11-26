package app.critters

import android.app.Application
import android.content.Context
import app.critters.settings.AppLanguage
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import app.critters.data.AmbientMusic
import app.critters.data.EventPump
import app.critters.notify.NotificationScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class App : Application() {
    @Inject lateinit var pump: EventPump
    @Inject lateinit var scheduler: NotificationScheduler
    @Inject lateinit var observers: Set<@JvmSuppressWildcards DefaultLifecycleObserver>
    @Inject lateinit var music: AmbientMusic
    @Inject lateinit var scope: CoroutineScope

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLanguage.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        pump.start()
        val lifecycle = ProcessLifecycleOwner.get().lifecycle
        observers.forEach(lifecycle::addObserver)
        music.start()
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = music.setForeground(true)
            override fun onStop(owner: LifecycleOwner) = music.setForeground(false)
        })
        // When the app goes to the background, schedule the next reminder from predicted thresholds.
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                scope.launch { scheduler.rescheduleFromState() }
            }
        })
    }
}
