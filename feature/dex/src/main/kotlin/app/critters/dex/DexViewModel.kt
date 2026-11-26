package app.critters.dex

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.critters.data.InviteResult
import app.critters.data.PetRepository
import app.critters.data.VisitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import app.critters.sim.Species
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class DexViewModel @Inject constructor(repository: PetRepository, private val visits: VisitRepository) : ViewModel() {
    /** Recomputed whenever the pet changes, so hatching or growing up updates the code to share. */
    val myCode: StateFlow<String?> = repository.pet
        .map { visits.myCode() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _invite = MutableStateFlow<InviteResult?>(null)
    val invite: StateFlow<InviteResult?> = _invite

    /** Forgets the last invite result, once the user starts typing another code. */
    fun clearInvite() {
        _invite.value = null
    }

    fun invite(code: String) {
        viewModelScope.launch { _invite.value = visits.invite(code) }
    }

    val discovered: StateFlow<Set<Species>> = repository.discovered
        .map { names -> names.mapNotNull { n -> Species.entries.firstOrNull { it.name == n } }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())
}
