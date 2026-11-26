package app.critters.minigames

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import app.critters.ui.BigButton
import app.critters.ui.KawaiiCard
import app.critters.ui.LocalPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun BubblePopScreen(onExit: () -> Unit, modifier: Modifier = Modifier, viewModel: GamesViewModel = hiltViewModel()) {
    var round by remember { mutableIntStateOf(0) }
    val engine = remember(round) { viewModel.newBubblePop() }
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
    val canvasDescription = stringResource(R.string.bubbles_canvas_description)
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
                        detectTapGestures {
                            engine.tap(it.x / size.width, it.y / size.height, size.width.toFloat() / size.height)
                        }
                    },
            ) {
                @Suppress("UNUSED_EXPRESSION") frame // read so the canvas redraws every frame
                drawRoundRect(palette.accentSoft, cornerRadius = CornerRadius(48f))
                val r = BubblePopEngine.RADIUS * size.height
                engine.bubbles.forEach { b ->
                    val center = Offset(b.x * size.width, b.y * size.height)
                    if (b.spiky) {
                        // Spikes make the danger readable without relying on colour.
                        for (i in 0 until 8) {
                            val angle = i * Math.PI / 4
                            val dir = Offset(Math.cos(angle).toFloat(), Math.sin(angle).toFloat())
                            drawLine(Color(0xFF7A6A8C), center + dir * r, center + dir * (r * 1.45f), 5f)
                        }
                        drawCircle(Color(0xFF7A6A8C), r, center)
                    } else {
                        drawCircle(Color(0xFF8CCBF2).copy(alpha = 0.75f), r, center)
                        drawCircle(Color.White.copy(alpha = 0.7f), r * 0.25f, center + Offset(-r * 0.35f, -r * 0.35f))
                    }
                }
            }
        }
        if (done) {
            KawaiiCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.bubbles_result, engine.score), style = MaterialTheme.typography.titleMedium)
                BigButton(stringResource(R.string.snack_again), Modifier.fillMaxWidth().padding(top = 8.dp)) { round++ }
                BigButton(stringResource(R.string.snack_back), Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onExit)
            }
        } else {
            Text(stringResource(R.string.bubbles_hint), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun FeedSortScreen(onExit: () -> Unit, modifier: Modifier = Modifier, viewModel: GamesViewModel = hiltViewModel()) {
    var round by remember { mutableIntStateOf(0) }
    val engine = remember(round) { viewModel.newFeedSort() }
    var frame by remember { mutableIntStateOf(0) }

    LaunchedEffect(engine) {
        var last = withFrameNanosCompat()
        while (!engine.finished) {
            val now = withFrameNanosCompat()
            engine.tick((now - last) / 1_000_000)
            last = now
            frame++
        }
        frame++
        viewModel.report(engine.score)
    }

    @Suppress("UNUSED_EXPRESSION") frame // read so the screen redraws as the engine changes
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.sort_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.sort_status, engine.score, engine.livesLeft), style = MaterialTheme.typography.titleMedium)
        if (!engine.finished) {
            val snack = engine.current.emoji
            val snackDescription = stringResource(R.string.sort_snack, snack)
            Text(stringResource(R.string.sort_hint), style = MaterialTheme.typography.bodyMedium)
            Text(
                snack,
                fontSize = 96.sp,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = snackDescription },
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            LinearProgressIndicator(
                progress = { (engine.timeLeftMs.toFloat() / engine.limitMs).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = LocalPalette.current.accent,
                trackColor = LocalPalette.current.accentSoft,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigButton(stringResource(R.string.sort_sweet), Modifier.weight(1f), "🍬") { engine.sort(Taste.Sweet); frame++ }
                BigButton(stringResource(R.string.sort_salty), Modifier.weight(1f), "🧂") { engine.sort(Taste.Salty); frame++ }
                BigButton(stringResource(R.string.sort_yucky), Modifier.weight(1f), "🤢") { engine.sort(Taste.Yucky); frame++ }
            }
        } else {
            KawaiiCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.sort_result, engine.score), style = MaterialTheme.typography.titleMedium)
                BigButton(stringResource(R.string.snack_again), Modifier.fillMaxWidth().padding(top = 8.dp)) { round++ }
                BigButton(stringResource(R.string.snack_back), Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onExit)
            }
        }
    }
}

private val SIMON_SYMBOLS = listOf("⭐", "❤️", "🌙", "🍀")
private val SIMON_COLORS = listOf(Color(0xFFF7D774), Color(0xFFFF8FB1), Color(0xFF9DB4F2), Color(0xFF8FD6A8))

@Composable
fun SimonScreen(onExit: () -> Unit, modifier: Modifier = Modifier, viewModel: GamesViewModel = hiltViewModel()) {
    var round by remember { mutableIntStateOf(0) }
    val engine = remember(round) { viewModel.newSimon() }
    var tick by remember { mutableIntStateOf(0) }
    var lit by remember(round) { mutableStateOf<Int?>(null) }
    var showing by remember(round) { mutableStateOf(true) }
    var reported by remember(round) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    @Suppress("UNUSED_EXPRESSION") tick

    // Replay the whole sequence at the start and after each completed round.
    LaunchedEffect(engine, engine.sequence.size) {
        if (engine.finished) return@LaunchedEffect
        showing = true
        delay(600)
        for (pad in engine.sequence) {
            lit = pad
            delay(500)
            lit = null
            delay(200)
        }
        showing = false
    }
    LaunchedEffect(tick, engine) {
        if (engine.finished && !reported) {
            reported = true
            viewModel.report(engine.score)
        }
    }

    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.simon_title), style = MaterialTheme.typography.titleLarge)
        if (!engine.finished) {
            Text(stringResource(R.string.simon_level, engine.completed + 1), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(if (showing) R.string.simon_watch else R.string.simon_go), style = MaterialTheme.typography.bodyMedium)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            (0 until engine.pads).chunked(2).forEach { rowPads ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowPads.forEach { pad ->
                        val description = stringResource(R.string.simon_pad, pad + 1) + " " + SIMON_SYMBOLS[pad]
                        val on = lit == pad
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = SIMON_COLORS[pad].copy(alpha = if (on) 1f else 0.45f),
                            shadowElevation = if (on) 8.dp else 1.dp,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .semantics { contentDescription = description; role = Role.Button }
                                .clickable(enabled = !showing && !engine.finished) {
                                    scope.launch {
                                        lit = pad
                                        delay(150)
                                        lit = null
                                    }
                                    engine.tap(pad)
                                    tick++
                                },
                        ) {
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(SIMON_SYMBOLS[pad], fontSize = 44.sp)
                            }
                        }
                    }
                }
            }
        }
        if (engine.finished) {
            KawaiiCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.simon_result, engine.score), style = MaterialTheme.typography.titleMedium)
                BigButton(stringResource(R.string.snack_again), Modifier.fillMaxWidth().padding(top = 8.dp)) { round++ }
                BigButton(stringResource(R.string.snack_back), Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onExit)
            }
        }
    }
}
