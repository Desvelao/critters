package app.critters.nfc

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.critters.data.RoutineRepository
import app.critters.sim.RoutineId
import app.critters.ui.LocalPalette
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import app.critters.ui.KawaiiCard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RoutinesViewModel @Inject constructor(
    private val tapper: RoutineTapper,
    routines: RoutineRepository,
    private val clock: Clock,
) : ViewModel() {
    /** The routines the user turned on, with when each was last done. */
    val enabled = routines.enabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val lastDone = routines.lastDone.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** The routine just counted by hand, and what happened. */
    private val _last = MutableStateFlow<Pair<RoutineId, TapResult>?>(null)
    val last: StateFlow<Pair<RoutineId, TapResult>?> = _last

    fun done(routine: RoutineId) {
        viewModelScope.launch { _last.value = routine to tapper.tap(routine) }
    }

    fun now() = clock.instant()
    fun zone() = clock.zone
}

private fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

@Composable
fun RoutinesScreen(
    onManage: () -> Unit,
    onHistory: (RoutineId?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoutinesViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val activity = context.activity()
    val last by viewModel.last.collectAsStateWithLifecycle()
    val routines by viewModel.enabled.collectAsStateWithLifecycle()
    val lastDone by viewModel.lastDone.collectAsStateWithLifecycle()
    val names = routines.orEmpty().associateBy { it.id }
    var writing by remember { mutableStateOf<RoutineId?>(null) }
    var writeResult by remember { mutableStateOf<WriteResult?>(null) }
    val nfc = remember { activity?.let(TagWriter::state) ?: NfcState.Unavailable }

    DisposableEffect(writing) {
        val routine = writing
        if (routine != null && activity != null) TagWriter.start(activity, routine) { result ->
            writeResult = result
            writing = null
        }
        onDispose { activity?.let(TagWriter::stop) }
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.routines_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.routines_intro), style = MaterialTheme.typography.bodyMedium)
        when (nfc) {
            NfcState.Unavailable -> Text(stringResource(R.string.nfc_unavailable), style = MaterialTheme.typography.bodyMedium)
            NfcState.Disabled -> Text(stringResource(R.string.nfc_disabled), style = MaterialTheme.typography.bodyMedium)
            NfcState.Ready -> Unit
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onManage, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.routines_manage)) }
            OutlinedButton({ onHistory(null) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.routines_all_history)) }
        }
        last?.let { (routine, result) ->
            val name = names[routine]?.let { routineName(it) } ?: routine.id
            Text(
                stringResource(
                    when (result) {
                        TapResult.Counted -> R.string.routine_counted
                        TapResult.Recent -> R.string.routine_recent
                        TapResult.Off -> R.string.routine_off
                    },
                    name,
                ),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        writeResult?.let {
            Text(
                stringResource(if (it == WriteResult.Written) R.string.tag_written else R.string.tag_failed),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        writing?.let {
            Text(stringResource(R.string.tag_hold, names[it]?.let { r -> routineName(r) } ?: it.id), style = MaterialTheme.typography.titleMedium)
        }
        if (routines?.isEmpty() == true) {
            Text(stringResource(R.string.routines_empty), style = MaterialTheme.typography.bodyMedium)
        }
        routines.orEmpty().forEach { r ->
            val routine = r.id
            KawaiiCard(Modifier.fillMaxWidth()) {
                Text(r.emoji + "  " + routineName(r), style = MaterialTheme.typography.titleMedium)
                val at = lastDone[routine]
                Text(
                    if (at == null) stringResource(R.string.routine_never)
                    else stringResource(R.string.routine_last_done, whenText(at, viewModel.now(), viewModel.zone())),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalPalette.current.inkSoft,
                )
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ viewModel.done(routine) }, Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.routine_done))
                    }
                    TextButton({ onHistory(routine) }, Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.routine_history))
                    }
                }
                if (nfc == NfcState.Ready) {
                    OutlinedButton(
                        { writeResult = null; writing = if (writing == routine) null else routine },
                        Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(if (writing == routine) R.string.tag_cancel else R.string.tag_write))
                    }
                }
            }
        }
    }
}
