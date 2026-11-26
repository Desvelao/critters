package app.critters.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.critters.sim.Mood
import app.critters.ui.BigButton
import app.critters.ui.ChoiceChip
import app.critters.ui.KawaiiCard
import app.critters.ui.LocalPalette
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
private fun Mood.label(): String = stringResource(
    when (this) {
        Mood.Great -> R.string.mood_great
        Mood.Good -> R.string.mood_good
        Mood.Okay -> R.string.mood_okay
        Mood.Low -> R.string.mood_low
        Mood.Rough -> R.string.mood_rough
    },
)

@Composable
fun JournalScreen(modifier: Modifier = Modifier, viewModel: JournalViewModel = hiltViewModel()) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val pulled by viewModel.pulled.collectAsStateWithLifecycle()
    val notes = gratitudeNotes(entries)
    var weeksBack by rememberSaveable { mutableIntStateOf(0) }
    val today = viewModel.today()
    val week = weekMoods(entries, today.minusWeeks(weeksBack.toLong()), viewModel.zone())
    val prevDesc = stringResource(R.string.journal_prev_week)
    val nextDesc = stringResource(R.string.journal_next_week)
    val range = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    val time = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
    LazyColumn(
        modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text(stringResource(R.string.journal_title), style = MaterialTheme.typography.titleLarge) }
        item {
            KawaiiCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { weeksBack++ },
                        Modifier.size(48.dp).semantics { contentDescription = prevDesc },
                    ) {
                        Text("‹", style = MaterialTheme.typography.headlineSmall)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            stringResource(if (weeksBack == 0) R.string.journal_week else R.string.journal_week_past),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            range.format(week.first().date) + " – " + range.format(week.last().date),
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalPalette.current.inkSoft,
                        )
                    }
                    IconButton(
                        onClick = { weeksBack-- },
                        Modifier.size(48.dp).semantics { contentDescription = nextDesc },
                        enabled = weeksBack > 0,
                    ) {
                        Text("›", style = MaterialTheme.typography.headlineSmall)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    val none = stringResource(R.string.journal_no_checkin)
                    week.forEach { day ->
                        val moodText = day.mood?.label() ?: none
                        val desc = stringResource(R.string.journal_day_description, day.date.dayOfWeek.shortLabel(), moodText)
                        Column(
                            Modifier.semantics(mergeDescendants = true) { contentDescription = desc },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(day.mood?.emoji ?: "·", style = MaterialTheme.typography.headlineSmall)
                            Text(day.date.dayOfWeek.shortLabel(), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        item {
            KawaiiCard(Modifier.fillMaxWidth()) {
                Text("🫙  " + stringResource(R.string.jar_title), style = MaterialTheme.typography.titleMedium)
                Text(pluralStringResource(R.plurals.jar_count, notes.size, notes.size), style = MaterialTheme.typography.bodyMedium)
                pulled?.let {
                    Text("“$it”", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleMedium)
                }
                if (notes.isEmpty()) {
                    Text(stringResource(R.string.jar_empty), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium)
                } else {
                    BigButton(stringResource(R.string.jar_pull), Modifier.fillMaxWidth().padding(top = 8.dp)) { viewModel.pull() }
                }
            }
        }
        if (entries.isEmpty()) {
            item { Text(stringResource(R.string.journal_empty), style = MaterialTheme.typography.bodyMedium) }
        }
        items(entries, key = { it.at.toEpochMilli() }) { entry ->
            KawaiiCard(Modifier.fillMaxWidth()) {
                Text("${entry.mood.emoji}  ${entry.mood.label()}", style = MaterialTheme.typography.titleMedium)
                Text(
                    time.format(entry.at.atZone(viewModel.zone())),
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalPalette.current.inkSoft,
                )
                entry.note?.let { Text(it, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

@Composable
fun MoodCheckInScreen(onDone: () -> Unit, modifier: Modifier = Modifier, viewModel: JournalViewModel = hiltViewModel()) {
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    var mood by remember { mutableStateOf<Mood?>(null) }
    var note by remember { mutableStateOf("") }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (saved) {
            Text(stringResource(R.string.checkin_saved), style = MaterialTheme.typography.titleMedium)
            BigButton(stringResource(android.R.string.ok), Modifier.fillMaxWidth()) {
                viewModel.reset()
                onDone()
            }
            return@Column
        }
        Text(stringResource(R.string.checkin_title), style = MaterialTheme.typography.titleLarge)
        // Chips wrap onto more lines, so a label is never squeezed into a narrow column.
        FlowRow(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Mood.entries.forEach { m ->
                ChoiceChip("${m.emoji}  ${m.label()}", mood == m) { mood = m }
            }
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.checkin_note_label)) },
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Start),
        )
        BigButton(stringResource(R.string.checkin_save), Modifier.fillMaxWidth(), enabled = mood != null) {
            mood?.let { viewModel.save(it, note) }
        }
    }
}
