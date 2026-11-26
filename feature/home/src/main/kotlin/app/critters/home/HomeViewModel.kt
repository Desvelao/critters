package app.critters.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.critters.data.PetRepository
import app.critters.data.SettingsRepository
import app.critters.data.ShopRepository
import app.critters.data.VisitRepository
import app.critters.sim.Season
import app.critters.sim.VisitCard
import app.critters.sim.seasonOf
import java.time.LocalDate
import app.critters.sim.ShopItem
import app.critters.sim.PetEvent
import app.critters.sim.PetState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

/** Night is 21:00 to 06:00 on the device clock. */
fun isNightHour(hour: Int): Boolean = hour >= 21 || hour < 6

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: PetRepository,
    shop: ShopRepository,
    private val visits: VisitRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
    val config: HomeConfig,
) : ViewModel() {
    val pet: StateFlow<PetState?> = repository.pet.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Items on display in the room (always empty in Life, which has no shop). */
    val room: StateFlow<List<ShopItem>> = shop.placed.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** A friend's critter staying for the day, if any. */
    val visitor: StateFlow<VisitCard?> = visits.visitor.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _season = MutableStateFlow(seasonOf(LocalDate.now(clock)))
    val season: StateFlow<Season> = _season

    private val _eating = MutableStateFlow(false)
    val eating: StateFlow<Boolean> = _eating

    private val _night = MutableStateFlow(isNightHour(clock.instant().atZone(clock.zone).hour))
    val night: StateFlow<Boolean> = _night

    /** Catches the pet up with real time; the screen calls this while it is visible. */
    fun refresh() {
        viewModelScope.launch {
            repository.refresh()
            visits.expire()
            _season.value = seasonOf(LocalDate.now(clock), settings.current().southernHemisphere)
            _night.update { isNightHour(clock.instant().atZone(clock.zone).hour) }
        }
    }

    fun perform(action: HomeAction.Dispatch) {
        viewModelScope.launch {
            val event = action.event(clock.instant())
            repository.dispatch(event)
            if (event is PetEvent.Fed) {
                _eating.value = true
                delay(1_500)
                _eating.value = false
            }
        }
    }

    fun newEgg() {
        viewModelScope.launch { repository.newPet() }
    }
}
