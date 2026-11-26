package app.critters.signals

import androidx.lifecycle.DefaultLifecycleObserver
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
abstract class SignalsModule {
    @Binds @IntoSet
    abstract fun bedtimeTracker(tracker: BedtimeTracker): DefaultLifecycleObserver

    @Binds @IntoSet
    abstract fun stepTracker(tracker: StepTracker): DefaultLifecycleObserver
}
