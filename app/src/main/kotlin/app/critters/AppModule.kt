package app.critters

import androidx.lifecycle.DefaultLifecycleObserver
import app.critters.data.IntentHandler
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {
    /** Flavor features (such as Life's bedtime tracker) add observers here; may be empty. */
    @Multibinds
    abstract fun lifecycleObservers(): Set<DefaultLifecycleObserver>

    /** Flavor features (such as Life's NFC routines) may handle launch intents; may be empty. */
    @Multibinds
    abstract fun intentHandlers(): Set<IntentHandler>
}
