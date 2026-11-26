package app.critters.signals

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.critters.notify.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BedtimeUi(val enabled: Boolean = false, val minute: Int = BedtimeKeys.DEFAULT_MINUTE)

@HiltViewModel
class BedtimeViewModel @Inject constructor(
    private val store: DataStore<Preferences>,
    private val scheduler: NotificationScheduler,
) : ViewModel() {
    val ui: StateFlow<BedtimeUi> = store.data
        .map { BedtimeUi(it[BedtimeKeys.ENABLED] ?: false, it[BedtimeKeys.MINUTE] ?: BedtimeKeys.DEFAULT_MINUTE) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BedtimeUi())

    fun setEnabled(on: Boolean) {
        viewModelScope.launch {
            store.edit {
                it[BedtimeKeys.ENABLED] = on
                if (on) it[BedtimeKeys.REPORTED] = 0L
            }
            if (on) scheduler.scheduleBedtime(ui.value.minute) else scheduler.cancelBedtime()
        }
    }

    fun shift(deltaMinutes: Int) {
        viewModelScope.launch {
            val next = (ui.value.minute + deltaMinutes + 24 * 60) % (24 * 60)
            store.edit { it[BedtimeKeys.MINUTE] = next }
            if (ui.value.enabled) scheduler.scheduleBedtime(next)
        }
    }
}
