package app.critters.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.withTransaction
import app.critters.sim.EventSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindings {
    /** Flavors add their own sources with `@Binds @IntoSet`; this keeps the set valid when empty. */
    @Multibinds
    abstract fun eventSources(): Set<EventSource>

    @dagger.Binds
    abstract fun soundEffects(player: SoundPlayer): app.critters.sim.SoundEffects
}

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "critters.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) = seedRoutines(db)
            })
            .build()

    @Provides @Singleton
    fun transactor(db: AppDatabase): Transactor = object : Transactor {
        override suspend fun <T> run(block: suspend () -> T): T = db.withTransaction { block() }
    }

    @Provides fun petDao(db: AppDatabase): PetDao = db.petDao()
    @Provides fun dexDao(db: AppDatabase): DexDao = db.dexDao()
    @Provides fun moodDao(db: AppDatabase): MoodDao = db.moodDao()
    @Provides fun inventoryDao(db: AppDatabase): InventoryDao = db.inventoryDao()
    @Provides fun routineDao(db: AppDatabase): RoutineDao = db.routineDao()

    @Provides @Singleton
    fun dataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(produceFile = { context.preferencesDataStoreFile("settings") })

    @Provides @Singleton
    fun clock(): Clock = Clock.systemDefaultZone()

    @Provides @Singleton
    fun random(): kotlin.random.Random = kotlin.random.Random.Default

    @Provides @Singleton
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
