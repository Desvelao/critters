package app.critters.signals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Opt-in bedtime ritual, shown in the Life settings. */
@Composable
fun BedtimeSection(modifier: Modifier = Modifier, viewModel: BedtimeViewModel = hiltViewModel()) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.bedtime_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.bedtime_description), style = MaterialTheme.typography.bodyMedium)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(ui.enabled, role = Role.Switch, onValueChange = viewModel::setEnabled),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(R.string.bedtime_switch), Modifier.weight(1f))
            Switch(checked = ui.enabled, onCheckedChange = null)
        }
        if (ui.enabled) {
            Text(stringResource(R.string.bedtime_time, formatMinuteOfDay(ui.minute)), style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ viewModel.shift(-30) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.bedtime_earlier)) }
                OutlinedButton({ viewModel.shift(30) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.bedtime_later)) }
            }
        }
    }
}
