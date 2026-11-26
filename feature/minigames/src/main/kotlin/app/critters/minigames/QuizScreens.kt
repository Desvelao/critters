package app.critters.minigames

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import app.critters.creatures.Creatures
import app.critters.creatures.Expression
import app.critters.ui.BigButton
import app.critters.ui.CreatureView
import app.critters.ui.displayName

@Composable
private fun Feedback(correct: Boolean?) {
    if (correct == null) return
    Text(
        stringResource(if (correct) R.string.quiz_right else R.string.quiz_wrong),
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
fun NumberNibbleScreen(onExit: () -> Unit, modifier: Modifier = Modifier, viewModel: GamesViewModel = hiltViewModel()) {
    var round by remember { mutableIntStateOf(0) }
    val engine = remember(round) { viewModel.newNumberNibble() }
    var tick by remember { mutableIntStateOf(0) }
    var reported by remember(round) { mutableStateOf(false) }
    @Suppress("UNUSED_EXPRESSION") tick
    LaunchedEffect(tick, engine) {
        if (engine.finished && !reported) { reported = true; viewModel.report(engine.score) }
    }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.nibble_title), style = MaterialTheme.typography.titleLarge)
        if (!engine.finished) {
            Text(stringResource(R.string.quiz_round, engine.round + 1, engine.rounds), style = MaterialTheme.typography.titleMedium)
            Text("🐹  " + engine.question.text + " = ?", fontSize = 44.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                engine.question.options.forEach { value ->
                    BigButton(value.toString(), Modifier.weight(1f)) { engine.answer(value); tick++ }
                }
            }
            Feedback(engine.lastWasCorrect)
        } else {
            ResultCard(stringResource(R.string.nibble_result, engine.score), { round++ }, onExit)
        }
    }
}

@Composable
fun MoodMatchScreen(onExit: () -> Unit, modifier: Modifier = Modifier, viewModel: GamesViewModel = hiltViewModel()) {
    var round by remember { mutableIntStateOf(0) }
    val engine = remember(round) { viewModel.newMoodMatch() }
    var tick by remember { mutableIntStateOf(0) }
    var reported by remember(round) { mutableStateOf(false) }
    @Suppress("UNUSED_EXPRESSION") tick
    LaunchedEffect(tick, engine) {
        if (engine.finished && !reported) { reported = true; viewModel.report(engine.score) }
    }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.mood_title), style = MaterialTheme.typography.titleLarge)
        if (!engine.finished) {
            val r = engine.current
            Text(stringResource(R.string.quiz_round, engine.round + 1, engine.rounds), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.mood_hint), style = MaterialTheme.typography.bodyMedium)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                // Describe the species only: the description must not give the mood away.
                CreatureView(Creatures.of(r.species), r.mood, r.species.displayName(), Modifier.size(200.dp), animated = false)
            }
            r.options.forEach { mood ->
                BigButton(stringResource(moodLabel(mood)), Modifier.fillMaxWidth()) { engine.answer(mood); tick++ }
            }
            Feedback(engine.lastWasCorrect)
        } else {
            ResultCard(stringResource(R.string.mood_result, engine.score), { round++ }, onExit)
        }
    }
}

private fun moodLabel(e: Expression) = when (e) {
    Expression.Happy -> R.string.mood_happy
    Expression.Sleepy -> R.string.mood_sleepy
    Expression.Sad -> R.string.mood_sad
    Expression.Eating -> R.string.mood_eating
    Expression.Sick -> R.string.mood_sick
}
