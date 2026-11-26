package app.critters.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.critters.data.BackupManager
import app.critters.data.ImportSummary
import app.critters.data.Settings
import app.critters.data.SettingsRepository
import app.critters.notify.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val scheduler: NotificationScheduler,
    private val backup: BackupManager,
) : ViewModel() {
    suspend fun exportJson(): String = backup.export()
    suspend fun importJson(text: String): ImportSummary = backup.import(text)

    val settings: StateFlow<Settings> =
        repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Settings())

    /** Null until the stored value has loaded, so the first frame never flashes the wrong screen. */
    val onboarded: StateFlow<Boolean?> =
        repository.settings.map { it.onboarded }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun finishOnboarding() {
        viewModelScope.launch { repository.setOnboarded(true) }
    }

    fun setSouthernHemisphere(on: Boolean) {
        viewModelScope.launch { repository.setSouthernHemisphere(on) }
    }

    fun setSounds(on: Boolean) {
        viewModelScope.launch { repository.setSounds(on) }
    }

    fun setMusic(on: Boolean) {
        viewModelScope.launch { repository.setMusic(on) }
    }

    fun setMusicVolume(percent: Int) {
        viewModelScope.launch { repository.setMusicVolume(percent) }
    }

    fun setNotifications(on: Boolean) {
        viewModelScope.launch {
            repository.setNotifications(on)
            if (on) scheduler.rescheduleFromState() else scheduler.cancelAttention()
        }
    }

    /** Moves the quiet-hours window by whole hours; both ends shift together. */
    fun shiftDnd(startDeltaHours: Int, endDeltaHours: Int) {
        viewModelScope.launch {
            val s = repository.current()
            val day = 24 * 60
            repository.setDnd(
                (s.dndStartMinute + startDeltaHours * 60 + day) % day,
                (s.dndEndMinute + endDeltaHours * 60 + day) % day,
            )
        }
    }
}
