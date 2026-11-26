package app.critters.nfc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.critters.data.Routine
import app.critters.data.RoutineRepository
import app.critters.sim.RoutineId
import app.critters.ui.KawaiiCard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

/** One row of the history: when, and which routine (null if it has since been deleted). */
data class HistoryRow(val routine: Routine?, val id: RoutineId, val at: Instant)

/** The route argument holding the routine id; absent means the combined log of every routine. */
const val HISTORY_ARG = "id"

@HiltViewModel
class RoutineHistoryViewModel @Inject constructor(
    state: SavedStateHandle,
    repository: RoutineRepository,
    private val clock: Clock,
) : ViewModel() {
    private val routineId = state.get<String>(HISTORY_ARG)?.let(::RoutineId)

    private val entries = if (routineId != null) repository.history(routineId) else repository.recent()

    val rows = combine(entries, repository.all) { log, all ->
        val byId = all.associateBy { it.id }
        log.map { HistoryRow(byId[it.routine], it.routine, it.at) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The routine this screen is about, or null for the combined log. */
    val routine = repository.all.map { all -> all.firstOrNull { it.id == routineId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val isCombined = routineId == null
    fun now() = clock.instant()
    fun zone() = clock.zone
}

@Composable
fun RoutineHistoryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoutineHistoryViewModel = hiltViewModel(),
) {
    val rows by viewModel.rows.collectAsStateWithLifecycle()
    val routine by viewModel.routine.collectAsStateWithLifecycle()
    val title = when {
        viewModel.isCombined -> stringResource(R.string.history_title_all)
        else -> routine?.let { stringResource(R.string.history_title, routineName(it)) } ?: stringResource(R.string.routine_history)
    }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onBack, Modifier.heightIn(min = 48.dp)) { Text("← " + stringResource(R.string.routines_back)) }
            Text(title, style = MaterialTheme.typography.titleLarge)
        }
        if (rows?.isEmpty() == true) {
            Text(stringResource(R.string.history_empty), style = MaterialTheme.typography.bodyMedium)
        }
        LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(rows.orEmpty(), key = { "${it.id.id}@${it.at.toEpochMilli()}" }) { row ->
                KawaiiCard(Modifier.fillMaxWidth()) {
                    val label = row.routine?.let { it.emoji + "  " + routineName(it) } ?: row.id.id
                    Text(whenText(row.at, viewModel.now(), viewModel.zone()), style = MaterialTheme.typography.titleMedium)
                    if (viewModel.isCombined) Text(label, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
