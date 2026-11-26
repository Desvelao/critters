package app.critters.minigames

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import app.critters.ui.BigButton
import app.critters.ui.KawaiiCard
import app.critters.ui.LocalPalette

/** Every Classic mini-game: its route, card emoji and strings. */
enum class MiniGame(val route: String, val emoji: String, val title: Int, val description: Int) {
    SnackCatch("snackcatch", "🍪", R.string.games_snack_catch, R.string.games_snack_catch_description),
    Memory("memory", "🃏", R.string.games_memory, R.string.games_memory_description),
    BubblePop("bubbles", "🫧", R.string.games_bubbles, R.string.games_bubbles_description),
    FeedSort("feedsort", "🍽️", R.string.games_sort, R.string.games_sort_description),
    Simon("simon", "🎵", R.string.games_simon, R.string.games_simon_description),
    HopAlong("hopalong", "🐾", R.string.games_hop, R.string.games_hop_description),
    MoodMatch("moodmatch", "🎭", R.string.games_mood, R.string.games_mood_description),
    Peekaboo("peekaboo", "🕳️", R.string.games_peek, R.string.games_peek_description),
    Stack("stack", "🧁", R.string.games_stack, R.string.games_stack_description),
    Balloon("balloon", "🎈", R.string.games_balloon, R.string.games_balloon_description),
    NumberNibble("nibble", "🔢", R.string.games_nibble, R.string.games_nibble_description),
}

@Composable
fun GamesScreen(onPlay: (MiniGame) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.games_title), style = MaterialTheme.typography.titleLarge)
        MiniGame.entries.forEach { game ->
            KawaiiCard(Modifier.fillMaxWidth()) {
                Text(game.emoji + "  " + stringResource(game.title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(game.description), style = MaterialTheme.typography.bodyMedium)
                BigButton(stringResource(R.string.games_play), Modifier.fillMaxWidth().padding(top = 12.dp)) { onPlay(game) }
            }
        }
    }
}

@Composable
fun SnackCatchScreen(onExit: () -> Unit, modifier: Modifier = Modifier, viewModel: GamesViewModel = hiltViewModel()) {
    var round by remember { mutableIntStateOf(0) }
    val engine = remember(round) { viewModel.newSnackCatch() }
    var frame by remember { mutableIntStateOf(0) }
    var done by remember(round) { mutableStateOf(false) }

    LaunchedEffect(engine) {
        var last = withFrameNanosCompat()
        while (!engine.finished) {
            val now = withFrameNanosCompat()
            engine.tick((now - last) / 1_000_000)
            last = now
            frame++
        }
        done = true
        viewModel.report(engine.score)
    }

    val palette = LocalPalette.current
    val canvasDescription = stringResource(R.string.snack_canvas_description)
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.snack_score, engine.score) + "   " + stringResource(R.string.snack_time, engine.secondsLeft),
            style = MaterialTheme.typography.titleMedium,
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = canvasDescription }
                    .pointerInput(engine) {
                        detectDragGestures { change, _ -> engine.moveBasket(change.position.x / size.width) }
                    }
                    .pointerInput(engine) {
                        detectTapGestures { engine.moveBasket(it.x / size.width) }
                    },
            ) {
                @Suppress("UNUSED_EXPRESSION") frame // read so the canvas redraws every frame
                drawRoundRect(palette.accentSoft, cornerRadius = CornerRadius(48f))
                val w = size.width
                val h = size.height
                engine.snacks.forEach { s ->
                    val c = if (s.good) Color(0xFFF2B35E) else Color(0xFF7A6A8C)
                    val center = Offset(s.x * w, s.y * h)
                    drawCircle(c, 22f, center)
                    drawCircle(Color.White.copy(alpha = 0.6f), 6f, center + Offset(-7f, -7f))
                    if (!s.good) {
                        drawLine(Color.White, center + Offset(-8f, -2f), center + Offset(8f, -2f), 4f)
                    }
                }
                val bw = SnackCatchEngine.HALF_BASKET * 2 * w
                drawRoundRect(
                    palette.accent,
                    topLeft = Offset(engine.basketX * w - bw / 2, SnackCatchEngine.CATCH_Y * h),
                    size = Size(bw, 34f),
                    cornerRadius = CornerRadius(24f),
                )
            }
        }
        if (done) {
            KawaiiCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.snack_result, engine.score), style = MaterialTheme.typography.titleMedium)
                BigButton(stringResource(R.string.snack_again), Modifier.fillMaxWidth().padding(top = 8.dp)) { round++ }
                BigButton(stringResource(R.string.snack_back), Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onExit)
            }
        } else {
            Text(stringResource(R.string.snack_hint), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

internal suspend fun withFrameNanosCompat(): Long = androidx.compose.runtime.withFrameNanos { it }
