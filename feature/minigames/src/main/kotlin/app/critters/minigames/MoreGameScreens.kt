package app.critters.minigames

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import app.critters.ui.BigButton
import app.critters.ui.KawaiiCard
import app.critters.ui.LocalPalette
import kotlinx.coroutines.delay

@Composable
fun MemoryScreen(onExit: () -> Unit, modifier: Modifier = Modifier, viewModel: GamesViewModel = hiltViewModel()) {
    var round by remember { mutableIntStateOf(0) }
    val engine = remember(round) { viewModel.newMemory() }
    var tick by remember { mutableIntStateOf(0) }
    var reported by remember(round) { mutableStateOf(false) }
    @Suppress("UNUSED_EXPRESSION") tick
    LaunchedEffect(tick, engine) {
        if (engine.mismatch) {
            delay(900)
            engine.resolveMismatch()
            tick++
        }
        if (engine.finished && !reported) {
            reported = true
            viewModel.report(engine.score)
        }
    }
    val palette = LocalPalette.current
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.memory_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.memory_moves, engine.moves), style = MaterialTheme.typography.titleMedium)
        // A plain grid (not lazy): the engine is not Compose state, and a lazy item lambda that
        // captures nothing new would be skipped on `tick++`, leaving every card face down.
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            engine.cards.withIndex().chunked(3).forEach { rowCards ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowCards.forEach { (i, symbol) ->
                        val up = engine.isUp(i)
                        val hidden = stringResource(R.string.memory_card_hidden, i + 1)
                        val shown = stringResource(R.string.memory_card_shown, i + 1, symbol)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (up) palette.card else palette.accent,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .semantics { contentDescription = if (up) shown else hidden; role = Role.Button }
                                .clickable(enabled = !up) { engine.flip(i); tick++ },
                        ) {
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (up) symbol else "?", fontSize = 34.sp)
                            }
                        }
                    }
                }
            }
        }
        if (engine.finished) {
            KawaiiCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.memory_result, engine.moves, engine.score), style = MaterialTheme.typography.titleMedium)
                BigButton(stringResource(R.string.snack_again), Modifier.fillMaxWidth().padding(top = 8.dp)) { round++ }
                BigButton(stringResource(R.string.snack_back), Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onExit)
            }
        }
    }
}
