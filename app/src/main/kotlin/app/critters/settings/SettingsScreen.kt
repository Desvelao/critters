package app.critters.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.critters.data.BackupFormatException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.critters.BuildConfig
import app.critters.R
import app.critters.flavor.FlavorSettings
import app.critters.ui.ChoiceChip
import app.critters.ui.KawaiiCard

private sealed interface BackupMessage {
    data object Exported : BackupMessage
    data object Invalid : BackupMessage
    data object Failed : BackupMessage
    data class ImportedPet(val dexAdded: Int) : BackupMessage
    data class ImportedDex(val dexAdded: Int) : BackupMessage
}

private fun hhmm(minute: Int) = "%02d:%02d".format(minute / 60, minute % 60)

@Composable
fun SettingsScreen(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    // Notification permission is asked only when the user turns reminders on.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setNotifications(granted)
    }
    fun toggleNotifications(on: Boolean) {
        if (on && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else viewModel.setNotifications(on)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<BackupMessage?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            message = try {
                val text = viewModel.exportJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter()?.use { it.write(text) }
                        ?: error("no stream")
                }
                BackupMessage.Exported
            } catch (e: Exception) {
                BackupMessage.Failed
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            message = try {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("no stream")
                }
                val r = viewModel.importJson(text)
                if (r.petRestored) BackupMessage.ImportedPet(r.dexAdded) else BackupMessage.ImportedDex(r.dexAdded)
            } catch (e: BackupFormatException) {
                BackupMessage.Invalid
            } catch (e: Exception) {
                BackupMessage.Failed
            }
        }
    }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onBack, Modifier.heightIn(min = 48.dp)) { Text("← " + stringResource(R.string.settings_back)) }
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge)
        }
        KawaiiCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(settings.notificationsEnabled, role = Role.Switch, onValueChange = ::toggleNotifications),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_notifications), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.settings_notifications_hint), style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = settings.notificationsEnabled, onCheckedChange = null)
            }
            if (settings.notificationsEnabled) {
                Text(
                    stringResource(R.string.settings_quiet_hours, hhmm(settings.dndStartMinute), hhmm(settings.dndEndMinute)),
                    Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ viewModel.shiftDnd(-1, 0) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.settings_start_earlier)) }
                    OutlinedButton({ viewModel.shiftDnd(1, 0) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.settings_start_later)) }
                }
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ viewModel.shiftDnd(0, -1) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.settings_end_earlier)) }
                    OutlinedButton({ viewModel.shiftDnd(0, 1) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.settings_end_later)) }
                }
            }
        }
        KawaiiCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(settings.soundsEnabled, role = Role.Switch, onValueChange = viewModel::setSounds),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_sounds), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.settings_sounds_hint), style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = settings.soundsEnabled, onCheckedChange = null)
            }
        }
        KawaiiCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(settings.musicEnabled, role = Role.Switch, onValueChange = viewModel::setMusic),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_music), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.settings_music_hint), style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = settings.musicEnabled, onCheckedChange = null)
            }
            if (settings.musicEnabled) {
                val volumeLabel = stringResource(R.string.settings_music_volume)
                Text(volumeLabel, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodyLarge)
                Slider(
                    value = settings.musicVolume.toFloat(),
                    onValueChange = { viewModel.setMusicVolume(it.toInt()) },
                    valueRange = 0f..100f,
                    modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = volumeLabel },
                )
            }
        }
        KawaiiCard(Modifier.fillMaxWidth()) {
            var language by remember { mutableStateOf(AppLanguage.current(context)) }
            Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_language_hint), style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    AppLanguage.SYSTEM to stringResource(R.string.settings_language_system),
                    "en" to "English",
                    "es" to "Español",
                ).forEach { (tag, label) ->
                    ChoiceChip(label, language == tag, Modifier.weight(1f).fillMaxHeight()) {
                        if (language != tag) {
                            language = tag
                            AppLanguage.set(context, tag)
                            AppLanguage.recreateIfNeeded(context)
                        }
                    }
                }
            }
        }
        KawaiiCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.settings_hemisphere), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_southern_hint), style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip(stringResource(R.string.settings_northern), !settings.southernHemisphere, Modifier.weight(1f).fillMaxHeight()) {
                    viewModel.setSouthernHemisphere(false)
                }
                ChoiceChip(stringResource(R.string.settings_southern), settings.southernHemisphere, Modifier.weight(1f).fillMaxHeight()) {
                    viewModel.setSouthernHemisphere(true)
                }
            }
        }
        KawaiiCard(Modifier.fillMaxWidth()) { FlavorSettings() }
        KawaiiCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.backup_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.backup_hint), style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ exportLauncher.launch("critters-backup.json") }, Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.backup_export))
                }
                OutlinedButton({ importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }, Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.backup_import))
                }
            }
            message?.let { m ->
                val text = when (m) {
                    BackupMessage.Exported -> stringResource(R.string.backup_exported)
                    BackupMessage.Invalid -> stringResource(R.string.backup_invalid)
                    BackupMessage.Failed -> stringResource(R.string.backup_failed)
                    is BackupMessage.ImportedPet -> stringResource(R.string.backup_imported_pet, m.dexAdded)
                    is BackupMessage.ImportedDex -> stringResource(R.string.backup_imported_dex, m.dexAdded)
                }
                Text(text, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium) }
        }
        Text(
            stringResource(R.string.settings_about, stringResource(R.string.app_name), BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodySmall,
        )
        Text(stringResource(R.string.settings_privacy), style = MaterialTheme.typography.bodySmall)
    }
}
