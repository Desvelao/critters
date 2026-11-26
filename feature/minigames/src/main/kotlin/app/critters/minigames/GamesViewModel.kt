package app.critters.minigames

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.critters.data.PetRepository
import app.critters.sim.PetEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject
import kotlin.random.Random

@HiltViewModel
class GamesViewModel @Inject constructor(
    private val pets: PetRepository,
    private val clock: Clock,
    private val random: Random,
) : ViewModel() {
    // Engines get the injected Random, so every source of randomness is replaceable in tests.
    fun newSnackCatch() = SnackCatchEngine(random)
    fun newBubblePop() = BubblePopEngine(random)
    fun newFeedSort() = FeedSortEngine(random)
    fun newSimon() = SimonEngine(random)
    fun newHopAlong() = HopAlongEngine(random)
    fun newPeekaboo() = PeekabooEngine(random)
    fun newStack() = StackEngine()
    fun newBalloon() = BalloonEngine(random)
    fun newNumberNibble() = NumberNibbleEngine(random)
    fun newMoodMatch() = MoodMatchEngine(random)
    fun newMemory() = MemoryEngine(random)

    /** Coins and happiness for a finished round. Zero-score rounds pay nothing. */
    fun report(score: Int) {
        if (score <= 0) return
        viewModelScope.launch { pets.dispatch(PetEvent.MiniGameWon(score, clock.instant())) }
    }
}
