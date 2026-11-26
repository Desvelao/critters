package app.critters.nfc

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.critters.data.Routine
import app.critters.sim.RoutineId
import app.critters.sim.Routines
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The translated name of a preset routine, or null for ids that are not presets. */
internal fun presetNameRes(id: RoutineId): Int? = when (id) {
    Routines.breakfast -> R.string.routine_breakfast
    Routines.brushTeeth -> R.string.routine_brush
    Routines.walk -> R.string.routine_walk
    Routines.plants -> R.string.routine_plants
    Routines.stretch -> R.string.routine_stretch
    Routines.read -> R.string.routine_read
    Routines.tidy -> R.string.routine_tidy
    else -> null
}

/** What to call a routine: its own name if the user typed one, otherwise the translated preset name. */
fun Context.routineName(routine: Routine): String =
    routine.name ?: presetNameRes(routine.id)?.let(::getString) ?: routine.id.id

@Composable
fun routineName(routine: Routine): String = LocalContext.current.routineName(routine)

/** "Today, 08:15", "Yesterday, 21:40" or a full localised date and time. */
@Composable
fun whenText(at: Instant, now: Instant, zone: ZoneId): String {
    val time = at.atZone(zone).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
    return when (dayRelation(at, now, zone)) {
        DayRelation.Today -> stringResource(R.string.routine_when_today, time)
        DayRelation.Yesterday -> stringResource(R.string.routine_when_yesterday, time)
        DayRelation.Earlier -> at.atZone(zone).format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
    }
}

/** One switch per routine. Shared by the Manage screen and the first-run onboarding. */
@Composable
fun RoutineToggleList(
    routines: List<Routine>,
    onToggle: (Routine, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable (Routine) -> Unit = {},
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        routines.forEach { routine ->
            val name = routineName(routine)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .toggleable(routine.enabled, role = Role.Switch) { onToggle(routine, it) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(routine.emoji + "  " + name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = routine.enabled, onCheckedChange = null)
                }
                trailing(routine)
            }
        }
    }
}
