package app.critters.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Shared settings. Every integration is an opt-in toggle that defaults to off. */
data class Settings(
    val notificationsEnabled: Boolean = false,
    /** Do-not-disturb window, minutes after midnight. It may wrap past midnight. */
    val dndStartMinute: Int = 22 * 60,
    val dndEndMinute: Int = 7 * 60,
    /** Classic only: "Off", "Dies" or "RunsAway". */
    val deathMode: String = "Off",
    /** Classic only: "Easy", "Normal" or "Hard". */
    val difficulty: String = "Normal",
    /** Classic only: pauses the pet completely. */
    val vacation: Boolean = false,
    /** Life only: opt-in integrations. */
    val stepsEnabled: Boolean = false,
    val bridgeEnabled: Boolean = false,
    /** Sound effects are off until the user turns them on. */
    val soundsEnabled: Boolean = false,
    /** Ambient background music is off until the user turns it on; volume is 0 to 100. */
    val musicEnabled: Boolean = false,
    val musicVolume: Int = 40,
    /** Flips the seasons shown in the room by six months. */
    val southernHemisphere: Boolean = false,
    /** True once the first-run onboarding has been finished or skipped. */
    val onboarded: Boolean = false,
)

@Singleton
class SettingsRepository @Inject constructor(private val store: DataStore<Preferences>) {
    val settings: Flow<Settings> = store.data.map { p ->
        val d = Settings()
        Settings(
            notificationsEnabled = p[NOTIFY] ?: d.notificationsEnabled,
            dndStartMinute = p[DND_START] ?: d.dndStartMinute,
            dndEndMinute = p[DND_END] ?: d.dndEndMinute,
            deathMode = p[DEATH] ?: d.deathMode,
            difficulty = p[DIFFICULTY] ?: d.difficulty,
            vacation = p[VACATION] ?: d.vacation,
            stepsEnabled = p[STEPS] ?: d.stepsEnabled,
            bridgeEnabled = p[BRIDGE] ?: d.bridgeEnabled,
            soundsEnabled = p[SOUNDS] ?: d.soundsEnabled,
            musicEnabled = p[MUSIC] ?: d.musicEnabled,
            musicVolume = (p[MUSIC_VOLUME] ?: d.musicVolume).coerceIn(0, 100),
            southernHemisphere = p[SOUTHERN] ?: d.southernHemisphere,
            onboarded = p[ONBOARDED] ?: d.onboarded,
        )
    }

    suspend fun current(): Settings = settings.first()

    suspend fun setNotifications(on: Boolean) = store.edit { it[NOTIFY] = on }
    suspend fun setDnd(startMinute: Int, endMinute: Int) = store.edit { it[DND_START] = startMinute; it[DND_END] = endMinute }
    suspend fun setDeathMode(mode: String) = store.edit { it[DEATH] = mode }

    suspend fun setDifficulty(value: String) = store.edit { it[DIFFICULTY] = value }
    suspend fun setVacation(on: Boolean) = store.edit { it[VACATION] = on }
    suspend fun setSteps(on: Boolean) = store.edit { it[STEPS] = on }
    suspend fun setBridge(on: Boolean) = store.edit { it[BRIDGE] = on }
    suspend fun setSounds(on: Boolean) = store.edit { it[SOUNDS] = on }
    suspend fun setMusic(on: Boolean) = store.edit { it[MUSIC] = on }
    suspend fun setMusicVolume(percent: Int) = store.edit { it[MUSIC_VOLUME] = percent.coerceIn(0, 100) }
    suspend fun setSouthernHemisphere(on: Boolean) = store.edit { it[SOUTHERN] = on }

    suspend fun setOnboarded(done: Boolean) = store.edit { it[ONBOARDED] = done }

    private companion object {
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val NOTIFY = booleanPreferencesKey("notifications_enabled")
        val DND_START = intPreferencesKey("dnd_start")
        val DND_END = intPreferencesKey("dnd_end")
        val DEATH = stringPreferencesKey("death_mode")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val VACATION = booleanPreferencesKey("vacation")
        val STEPS = booleanPreferencesKey("steps_enabled")
        val BRIDGE = booleanPreferencesKey("bridge_enabled")
        val SOUNDS = booleanPreferencesKey("sounds_enabled")
        val MUSIC = booleanPreferencesKey("music_enabled")
        val MUSIC_VOLUME = intPreferencesKey("music_volume")
        val SOUTHERN = booleanPreferencesKey("southern_hemisphere")
    }
}

/** True when [minuteOfDay] falls inside the do-not-disturb window (which may wrap midnight). */
fun inDnd(minuteOfDay: Int, startMinute: Int, endMinute: Int): Boolean =
    if (startMinute == endMinute) false
    else if (startMinute < endMinute) minuteOfDay in startMinute until endMinute
    else minuteOfDay >= startMinute || minuteOfDay < endMinute
