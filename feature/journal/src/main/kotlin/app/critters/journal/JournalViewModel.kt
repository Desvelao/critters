package app.critters.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.critters.data.JournalRepository
import app.critters.data.MoodEntry
import app.critters.data.PetRepository
import app.critters.sim.Mood
import app.critters.sim.PetEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val journal: JournalRepository,
    private val pets: PetRepository,
    private val clock: Clock,
    private val random: kotlin.random.Random,
) : ViewModel() {
    val entries: StateFlow<List<MoodEntry>> =
        journal.recent().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved

    /** A note picked from the gratitude jar, or null before one is pulled. */
    private val _pulled = MutableStateFlow<String?>(null)
    val pulled: StateFlow<String?> = _pulled

    fun pull() {
        _pulled.value = pickNote(entries.value, random)
    }

    fun today(): LocalDate = LocalDate.now(clock)
    fun zone() = clock.zone

    fun save(mood: Mood, note: String) {
        viewModelScope.launch {
            journal.add(mood, note)
            pets.dispatch(PetEvent.MoodLogged(mood, clock.instant()))
            _saved.value = true
        }
    }

    fun reset() {
        _saved.value = false
    }
}
