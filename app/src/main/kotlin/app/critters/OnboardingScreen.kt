package app.critters

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.critters.flavor.FlavorOnboardingSettings
import app.critters.settings.SettingsViewModel
import app.critters.ui.BigButton
import app.critters.ui.ChoiceChip
import app.critters.ui.KawaiiCard

private const val STEPS = 3

/** First-run walkthrough: what the game is, how it works, and the settings worth choosing up front. */
@Composable
fun OnboardingScreen(onFinish: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    // Notification permission is asked only when the user turns reminders on.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setNotifications(granted)
    }
    fun toggleNotifications(on: Boolean) {
        if (on && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else viewModel.setNotifications(on)
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.onboarding_step, step + 1, STEPS),
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (step < STEPS - 1) {
                TextButton(onFinish, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.onboarding_skip)) }
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (step) {
                0 -> {
                    Text("🥚", style = MaterialTheme.typography.displayLarge)
                    Text(
                        stringResource(R.string.onboarding_welcome_title, stringResource(R.string.app_name)),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(stringResource(R.string.onboarding_welcome_body), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.settings_privacy), style = MaterialTheme.typography.bodyMedium)
                }
                1 -> {
                    Text(stringResource(R.string.onboarding_how_title), style = MaterialTheme.typography.headlineMedium)
                    listOf(R.string.onboarding_how_1, R.string.onboarding_how_2, R.string.onboarding_how_3).forEach {
                        KawaiiCard(Modifier.fillMaxWidth()) { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge) }
                    }
                    Text(stringResource(R.string.onboarding_dex), style = MaterialTheme.typography.bodyMedium)
                }
                else -> {
                    Text(stringResource(R.string.onboarding_settings_title), style = MaterialTheme.typography.headlineMedium)
                    Text(stringResource(R.string.onboarding_settings_hint), style = MaterialTheme.typography.bodyMedium)
                    KawaiiCard(Modifier.fillMaxWidth()) {
                        ToggleRow(
                            settings.notificationsEnabled,
                            stringResource(R.string.settings_notifications),
                            stringResource(R.string.settings_notifications_hint),
                            ::toggleNotifications,
                        )
                    }
                    KawaiiCard(Modifier.fillMaxWidth()) {
                        ToggleRow(
                            settings.soundsEnabled,
                            stringResource(R.string.settings_sounds),
                            stringResource(R.string.settings_sounds_hint),
                            viewModel::setSounds,
                        )
                    }
                    KawaiiCard(Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.settings_hemisphere), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.settings_southern_hint), style = MaterialTheme.typography.bodyMedium)
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp).height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ChoiceChip(stringResource(R.string.settings_northern), !settings.southernHemisphere, Modifier.weight(1f).fillMaxHeight()) {
                                viewModel.setSouthernHemisphere(false)
                            }
                            ChoiceChip(stringResource(R.string.settings_southern), settings.southernHemisphere, Modifier.weight(1f).fillMaxHeight()) {
                                viewModel.setSouthernHemisphere(true)
                            }
                        }
                    }
                    KawaiiCard(Modifier.fillMaxWidth()) { FlavorOnboardingSettings() }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) {
                TextButton({ step-- }, Modifier.heightIn(min = 56.dp)) { Text(stringResource(R.string.onboarding_back)) }
            }
            BigButton(
                stringResource(if (step < STEPS - 1) R.string.onboarding_next else R.string.onboarding_start),
                Modifier.weight(1f),
            ) { if (step < STEPS - 1) step++ else onFinish() }
        }
    }
}

@Composable
private fun ToggleRow(checked: Boolean, title: String, hint: String, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(hint, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
