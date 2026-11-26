package app.critters.flavor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.critters.data.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import app.critters.R
import app.critters.journal.JournalScreen
import app.critters.nfc.HISTORY_ARG
import app.critters.nfc.ManageRoutinesScreen
import app.critters.nfc.RoutineHistoryScreen
import app.critters.nfc.RoutineToggleList
import app.critters.nfc.RoutinesScreen
import androidx.navigation.NavType
import androidx.navigation.navArgument
import app.critters.data.RoutineRepository
import app.critters.nfc.R as NfcR
import app.critters.journal.MoodCheckInScreen
import app.critters.signals.BedtimeSection
import app.critters.signals.BreatheScreen
import app.critters.signals.FocusScreen
import app.critters.ui.KawaiiCard
import app.critters.ui.KawaiiPalette
import app.critters.ui.Palettes

val FlavorPalette: KawaiiPalette = Palettes.Life

fun NavGraphBuilder.flavorDestinations(nav: NavController) {
    composable("journal") { JournalScreen() }
    composable("mood") { MoodCheckInScreen(onDone = { nav.popBackStack() }) }
    composable("focus") { FocusScreen(onDone = { nav.popBackStack() }) }
    composable("breathe") { BreatheScreen(onDone = { nav.popBackStack() }) }
    composable("routines") {
        RoutinesScreen(
            onManage = { nav.navigate("routines/manage") },
            onHistory = { id -> nav.navigate(if (id == null) "routines/history" else "routines/history/${id.id}") },
        )
    }
    composable("routines/manage") { ManageRoutinesScreen(onBack = { nav.popBackStack() }) }
    composable("routines/history") { RoutineHistoryScreen(onBack = { nav.popBackStack() }) }
    composable(
        "routines/history/{$HISTORY_ARG}",
        arguments = listOf(navArgument(HISTORY_ARG) { type = NavType.StringType }),
    ) { RoutineHistoryScreen(onBack = { nav.popBackStack() }) }
}

@HiltViewModel
class LifeSettingsViewModel @Inject constructor(private val repository: SettingsRepository) : ViewModel() {
    val steps: StateFlow<Boolean> = repository.settings.map { it.stepsEnabled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val bridge: StateFlow<Boolean> = repository.settings.map { it.bridgeEnabled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setSteps(on: Boolean) {
        viewModelScope.launch { repository.setSteps(on) }
    }

    fun setBridge(on: Boolean) {
        viewModelScope.launch { repository.setBridge(on) }
    }
}

@Composable
private fun ToggleRow(checked: Boolean, label: String, hint: String, onChange: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked = checked, onCheckedChange = null)
        }
        Text(hint, style = MaterialTheme.typography.bodyMedium)
    }
}

@HiltViewModel
class LifeOnboardingViewModel @Inject constructor(private val routines: RoutineRepository) : ViewModel() {
    val all = routines.all.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setEnabled(routine: app.critters.data.Routine, on: Boolean) {
        viewModelScope.launch { routines.setEnabled(routine.id, on) }
    }
}

/** Life's first-run choice: which suggested routines to count. Its integrations stay opt-in under Settings. */
@Composable
fun FlavorOnboardingSettings(viewModel: LifeOnboardingViewModel = hiltViewModel()) {
    val routines by viewModel.all.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(NfcR.string.onboarding_routines_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(NfcR.string.onboarding_routines_hint), style = MaterialTheme.typography.bodyMedium)
        RoutineToggleList(routines.filter { !it.custom }, viewModel::setEnabled)
    }
}

@Composable
fun FlavorSettings(viewModel: LifeSettingsViewModel = hiltViewModel()) {
    val steps by viewModel.steps.collectAsStateWithLifecycle()
    val bridge by viewModel.bridge.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // The activity-recognition permission is only asked for when the user turns steps on.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setSteps(granted)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BedtimeSection()
        ToggleRow(steps, stringResource(R.string.steps_title), stringResource(R.string.steps_hint)) { on ->
            if (on && Build.VERSION.SDK_INT >= 29) permission.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            else viewModel.setSteps(on)
        }
        ToggleRow(
            bridge,
            stringResource(R.string.bridge_title),
            stringResource(R.string.bridge_hint, context.packageName + ".action.EVENT"),
            viewModel::setBridge,
        )
    }
}
