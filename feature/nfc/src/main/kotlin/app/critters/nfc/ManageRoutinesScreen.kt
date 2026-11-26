package app.critters.nfc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.critters.data.CUSTOM_ROUTINES_MAX
import app.critters.data.EMOJI_MAX_LENGTH
import app.critters.data.ROUTINE_NAME_MAX
import app.critters.data.Routine
import app.critters.data.RoutineRepository
import app.critters.data.isSingleEmoji
import app.critters.ui.KawaiiCard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ManageRoutinesViewModel @Inject constructor(private val repository: RoutineRepository) : ViewModel() {
    val routines = repository.all.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setEnabled(routine: Routine, on: Boolean) {
        viewModelScope.launch { repository.setEnabled(routine.id, on) }
    }

    fun add(name: String, emoji: String) {
        viewModelScope.launch { repository.addCustom(name, emoji) }
    }

    fun delete(routine: Routine) {
        viewModelScope.launch { repository.deleteCustom(routine.id) }
    }
}

@Composable
fun ManageRoutinesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ManageRoutinesViewModel = hiltViewModel(),
) {
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf("") }
    var emoji by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Routine?>(null) }
    val atLimit = routines.count { it.custom } >= CUSTOM_ROUTINES_MAX

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onBack, Modifier.heightIn(min = 48.dp)) { Text("← " + stringResource(R.string.routines_back)) }
            Text(stringResource(R.string.manage_title), style = MaterialTheme.typography.titleLarge)
        }
        Text(stringResource(R.string.manage_intro), style = MaterialTheme.typography.bodyMedium)
        KawaiiCard(Modifier.fillMaxWidth()) {
            RoutineToggleList(routines, viewModel::setEnabled) { routine ->
                if (routine.custom) {
                    TextButton({ deleting = routine }, Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.manage_delete))
                    }
                }
            }
        }
        KawaiiCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.manage_add_title), style = MaterialTheme.typography.titleMedium)
            if (atLimit) {
                Text(stringResource(R.string.manage_limit), style = MaterialTheme.typography.bodyMedium)
            } else {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(ROUTINE_NAME_MAX) },
                    label = { Text(stringResource(R.string.manage_name_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                // Any emoji can be typed here with the keyboard's emoji key; only a single emoji is accepted.
                val emojiValid = isSingleEmoji(emoji)
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it.filterNot(Char::isWhitespace).take(EMOJI_MAX_LENGTH) },
                    label = { Text(stringResource(R.string.manage_emoji_label)) },
                    supportingText = {
                        Text(stringResource(if (emoji.isNotEmpty() && !emojiValid) R.string.manage_emoji_error else R.string.manage_emoji_hint))
                    },
                    isError = emoji.isNotEmpty() && !emojiValid,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                OutlinedButton(
                    onClick = { viewModel.add(name, emoji); name = ""; emoji = "" },
                    enabled = name.isNotBlank() && emojiValid,
                    modifier = Modifier.padding(top = 12.dp).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.manage_add)) }
            }
        }
    }

    deleting?.let { routine ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.manage_delete_title, routineName(routine))) },
            text = { Text(stringResource(R.string.manage_delete_body)) },
            confirmButton = {
                TextButton({ viewModel.delete(routine); deleting = null }, Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.manage_delete))
                }
            },
            dismissButton = {
                TextButton({ deleting = null }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.manage_cancel)) }
            },
        )
    }
}
