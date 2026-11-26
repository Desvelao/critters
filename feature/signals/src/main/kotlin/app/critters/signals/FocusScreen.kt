package app.critters.signals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.critters.notify.PomodoroPhase
import app.critters.notify.PomodoroPlan
import app.critters.notify.pomodoroAt
import app.critters.ui.BigButton
import app.critters.ui.KawaiiCard
import kotlinx.coroutines.delay

@Composable
fun FocusScreen(onDone: () -> Unit, modifier: Modifier = Modifier, viewModel: FocusViewModel = hiltViewModel()) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onAway() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onBack() }
    Column(
        modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.focus_title), style = MaterialTheme.typography.titleLarge)
        when (val state = ui) {
            FocusUi.Idle -> {
                var pomodoro by rememberSaveable { mutableStateOf(false) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!pomodoro, { pomodoro = false }, { Text(stringResource(R.string.focus_mode_free)) })
                    FilterChip(pomodoro, { pomodoro = true }, { Text(stringResource(R.string.focus_mode_pomodoro)) })
                }
                val plan by viewModel.pomodoroPlan.collectAsStateWithLifecycle()
                KawaiiCard(Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(if (pomodoro) R.string.pomodoro_intro else R.string.focus_intro),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                if (pomodoro) {
                    KawaiiCard(Modifier.fillMaxWidth()) {
                        Stepper(stringResource(R.string.pomodoro_set_focus), plan.focus, "min", 5, PomodoroPlan.FOCUS_RANGE) {
                            viewModel.setPlan(plan.copy(focus = it))
                        }
                        Stepper(stringResource(R.string.pomodoro_set_short), plan.shortBreak, "min", 1, PomodoroPlan.SHORT_RANGE) {
                            viewModel.setPlan(plan.copy(shortBreak = it))
                        }
                        Stepper(stringResource(R.string.pomodoro_set_long), plan.longBreak, "min", 5, PomodoroPlan.LONG_RANGE) {
                            viewModel.setPlan(plan.copy(longBreak = it))
                        }
                        Stepper(stringResource(R.string.pomodoro_set_rounds), plan.rounds, "", 1, PomodoroPlan.ROUNDS_RANGE) {
                            viewModel.setPlan(plan.copy(rounds = it))
                        }
                        TextButton({ viewModel.setPlan(PomodoroPlan()) }, enabled = plan != PomodoroPlan()) {
                            Text(stringResource(R.string.pomodoro_reset))
                        }
                    }
                }
                BigButton(stringResource(R.string.focus_start), Modifier.fillMaxWidth(), "📚") {
                    if (pomodoro) viewModel.startPomodoro() else viewModel.start()
                }
            }
            is FocusUi.Pomodoro -> {
                val plan by viewModel.pomodoroPlan.collectAsStateWithLifecycle()
                var position by remember { mutableStateOf(pomodoroAt(state.startedAt, viewModel.now(), plan)) }
                LaunchedEffect(state.startedAt, plan) {
                    while (true) {
                        viewModel.syncPomodoro()
                        position = pomodoroAt(state.startedAt, viewModel.now(), plan)
                        delay(1_000)
                    }
                }
                val seconds = position.remaining.seconds
                KawaiiCard(Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(
                            when (position.phase) {
                                PomodoroPhase.Focus -> R.string.pomodoro_phase_focus
                                PomodoroPhase.Break -> R.string.pomodoro_phase_break
                                PomodoroPhase.LongBreak -> R.string.pomodoro_phase_long_break
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "%02d:%02d".format(seconds / 60, seconds % 60),
                        style = MaterialTheme.typography.displayMedium,
                    )
                    Text(
                        stringResource(R.string.pomodoro_round, position.round, plan.rounds),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        stringResource(R.string.pomodoro_done_rounds, position.completedRounds),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                BigButton(stringResource(R.string.pomodoro_stop), Modifier.fillMaxWidth(), "☀") { viewModel.stopPomodoro() }
            }
            is FocusUi.Active -> {
                var minutes by remember { mutableStateOf(0) }
                LaunchedEffect(state.startedAt) {
                    while (true) {
                        minutes = focusMinutes(state.startedAt, viewModel.now())
                        delay(15_000)
                    }
                }
                KawaiiCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.focus_active), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.focus_elapsed, minutes), style = MaterialTheme.typography.bodyLarge)
                }
                BigButton(stringResource(R.string.focus_wake), Modifier.fillMaxWidth(), "☀") { viewModel.wake() }
            }
            is FocusUi.Result -> {
                KawaiiCard(Modifier.fillMaxWidth()) {
                    Text(
                        if (state.minutes >= 1) stringResource(R.string.focus_result, state.minutes)
                        else stringResource(R.string.focus_result_short),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                BigButton(stringResource(R.string.focus_done), Modifier.fillMaxWidth()) {
                    viewModel.reset()
                    onDone()
                }
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: Int, unit: String, step: Int, range: IntRange, onChange: (Int) -> Unit) {
    val decrease = stringResource(R.string.pomodoro_decrease)
    val increase = stringResource(R.string.pomodoro_increase)
    val shown = if (unit.isEmpty()) "$value" else "$value $unit"
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        IconButton(
            { onChange(value - step) },
            Modifier.semantics { contentDescription = "${decrease} $label" },
            enabled = value - step >= range.first,
        ) { Text("−", style = MaterialTheme.typography.titleLarge) }
        Text(shown, Modifier.widthIn(min = 64.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        IconButton(
            { onChange(value + step) },
            Modifier.semantics { contentDescription = "${increase} $label" },
            enabled = value + step <= range.last,
        ) { Text("+", style = MaterialTheme.typography.titleLarge) }
    }
}
