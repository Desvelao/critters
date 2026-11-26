package app.critters.signals

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.critters.data.PetRepository
import app.critters.sim.PetEvent
import app.critters.creatures.Creatures
import app.critters.creatures.Expression
import app.critters.sim.Species
import app.critters.ui.BigButton
import app.critters.ui.CreatureView
import app.critters.ui.LocalPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

@HiltViewModel
class BreatheViewModel @Inject constructor(private val pets: PetRepository, private val clock: Clock) : ViewModel() {
    fun finished() {
        viewModelScope.launch { pets.dispatch(PetEvent.Breathed(clock.instant())) }
    }
}

private const val BREATHS = 5

private enum class Phase { Idle, In, Out, Done }

@Composable
fun BreatheScreen(onDone: () -> Unit, modifier: Modifier = Modifier, viewModel: BreatheViewModel = hiltViewModel()) {
    var running by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf(Phase.Idle) }
    var left by remember { mutableIntStateOf(BREATHS) }
    val size = remember { Animatable(0.45f) }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        for (i in BREATHS downTo 1) {
            left = i
            phase = Phase.In
            size.animateTo(1f, tween(4_000, easing = LinearEasing))
            phase = Phase.Out
            size.animateTo(0.45f, tween(6_000, easing = LinearEasing))
        }
        phase = Phase.Done
        running = false
        viewModel.finished()
    }

    Column(
        modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.breathe_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.breathe_intro), style = MaterialTheme.typography.bodyLarge)
        val color = LocalPalette.current.accent
        val soft = LocalPalette.current.accentSoft
        val nyuDescription = stringResource(R.string.breathe_nyu)
        Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(280.dp)) {
                drawCircle(soft, radius = this.size.minDimension / 2)
                drawCircle(color.copy(alpha = 0.45f), radius = this.size.minDimension / 2 * size.value)
            }
            // Nyu swells and shrinks with the breath, and closes its eyes while breathing out.
            CreatureView(
                Creatures.of(Species.Nyu),
                if (phase == Phase.Out) Expression.Sleepy else Expression.Happy,
                nyuDescription,
                Modifier.size((110 + 90 * size.value).dp),
            )
        }
        Text(
            when (phase) {
                Phase.Idle -> ""
                Phase.In -> stringResource(R.string.breathe_in)
                Phase.Out -> stringResource(R.string.breathe_out)
                Phase.Done -> stringResource(R.string.breathe_done)
            },
            style = MaterialTheme.typography.titleMedium,
        )
        if (running) Text(stringResource(R.string.breathe_left, left), style = MaterialTheme.typography.bodyMedium)
        when {
            phase == Phase.Done -> BigButton(stringResource(android.R.string.ok), Modifier.fillMaxWidth()) { onDone() }
            !running -> BigButton(stringResource(R.string.breathe_start), Modifier.fillMaxWidth(), "🌬") { running = true }
        }
    }
}
