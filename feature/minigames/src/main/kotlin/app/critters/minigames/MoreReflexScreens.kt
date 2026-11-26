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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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

/** Result card shared by the newer games. [message] already holds the formatted result text. */
@Composable
internal fun ResultCard(message: String, onAgain: () -> Unit, onExit: () -> Unit) {
    KawaiiCard(Modifier.fillMaxWidth()) {
        Text(message, style = MaterialTheme.typography.titleMedium)
        BigButton(stringResource(R.string.snack_again), Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onAgain)
        BigButton(stringResource(R.string.snack_back), Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onExit)
    }
}

/** Drives [tick] once per frame until [finished], bumping nothing itself; callers bump a frame counter. */
internal suspend fun runFrames(finished: () -> Boolean, tick: (Long) -> Unit) {
    var last = withFrameNanosCompat()
    while (!finished()) {
        val now = withFrameNanosCompat()
        tick((now - last) / 1_000_000)
        last = now
    }
}

@Composable
fun HopAlongScreen(onExit: () -> Unit, modifier: Modifier = Modifier, viewModel: GamesViewModel = hiltViewModel()) {
    var round by remember { mutableIntStateOf(0) }
    val engine = remember(round) { viewModel.newHopAlong() }
    var frame by remember { mutableIntStateOf(0) }
    var done by remember(round) { mutableStateOf(false) }
    LaunchedEffect(engine) {
        runFrames({ engine.finished }) { engine.tick(it); frame++ }
        done = true
        viewModel.report(engine.score)
    }
    val palette = LocalPalette.current
    val description = stringResource(R.string.hop_canvas_description)
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.snack_score, engine.score) + "   " + stringResource(R.string.snack_time, engine.secondsLeft),
            style = MaterialTheme.typography.titleMedium,
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = description; role = Role.Button }
                    .pointerInput(engine) { detectTapGestures { engine.jump() } },
            ) {
                @Suppress("UNUSED_EXPRESSION") frame
                drawRoundRect(palette.accentSoft, cornerRadius = CornerRadius(48f))
                val ground = size.height * 0.8f
                drawLine(palette.inkSoft, Offset(0f, ground), Offset(size.width, ground), 6f)
                engine.obstacles.forEach { o ->
                    val w = HopAlongEngine.HALF_WIDTH * 2 * size.width
                    val h = HopAlongEngine.OBSTACLE_H * size.height
                    drawRoundRect(Color(0xFF7A6A8C), Offset(o.x * size.width - w / 2, ground - h), Size(w, h), CornerRadius(12f))
                }
                val r = size.height * 0.05f
                val c = Offset(HopAlongEngine.CRITTER_X * size.width, ground - engine.height * size.height - r)
                drawCircle(palette.accent, r, c)
                drawCircle(Color.White, r * 0.22f, c + Offset(r * 0.35f, -r * 0.2f))
            }
        }
        if (done) {
            ResultCard(stringResource(R.string.hop_result, engine.score), { round++ }, onExit)
        } else {
            Text(stringResource(R.string.hop_hint), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun PeekabooScreen(onExit: () -> Unit, modifier: Modifier = Modifier, viewModel: GamesViewModel = hiltViewModel()) {
    var round by remember { mutableIntStateOf(0) }
    val engine = remember(round) { viewModel.newPeekaboo() }
    var frame by remember { mutableIntStateOf(0) }
    var done by remember(round) { mutableStateOf(false) }
    LaunchedEffect(engine) {
        runFrames({ engine.finished }) { engine.tick(it); frame++ }
        done = true
        frame++
        viewModel.report(engine.score)
    }
    val palette = LocalPalette.current
    @Suppress("UNUSED_EXPRESSION") frame
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.snack_score, engine.score) + "   " + stringResource(R.string.snack_time, engine.secondsLeft),
            style = MaterialTheme.typography.titleMedium,
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            (0 until PeekabooEngine.HOLES).chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { hole ->
                        val popper = engine.popperAt(hole)
                        val label = when {
                            popper == null -> stringResource(R.string.peek_hole, hole + 1)
                            popper.grumpy -> stringResource(R.string.peek_grumpy, hole + 1)
                            else -> stringResource(R.string.peek_friend, hole + 1)
                        }
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = if (popper == null) palette.accentSoft else palette.card,
                            shadowElevation = if (popper == null) 0.dp else 3.dp,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .semantics { contentDescription = label; role = Role.Button }
                                .clickable(enabled = !done) { engine.tap(hole); frame++ },
                        ) {
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    when {
                                        popper == null -> "🕳️"
                                        popper.grumpy -> "😾"
                                        else -> "🐰"
                                    },
                                    fontSize = 40.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
        if (done) {
            ResultCard(stringResource(R.string.peek_result, engine.score), { round++ }, onExit)
        } else {
            Text(stringResource(R.string.peek_hint), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun StackScreen(onExit: () -> Unit, modifier: Modifier = Modifier, viewModel: GamesViewModel = hiltViewModel()) {
    var round by remember { mutableIntStateOf(0) }
    val engine = remember(round) { viewModel.newStack() }
    var frame by remember { mutableIntStateOf(0) }
    var reported by remember(round) { mutableStateOf(false) }
    var done by remember(round) { mutableStateOf(false) }
    var score by remember(round) { mutableIntStateOf(0) }
    LaunchedEffect(engine) {
        runFrames({ engine.finished }) { engine.tick(it); frame++ }
        frame++
        score = engine.score
        done = true
        if (!reported) { reported = true; viewModel.report(engine.score) }
    }
    val palette = LocalPalette.current
    val description = stringResource(R.string.stack_canvas_description)
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.stack_height, score), style = MaterialTheme.typography.titleMedium)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = description; role = Role.Button }
                    .pointerInput(engine) { detectTapGestures { engine.drop(); score = engine.score; if (engine.finished) done = true; frame++ } },
            ) {
                @Suppress("UNUSED_EXPRESSION") frame
                drawRoundRect(palette.accentSoft, cornerRadius = CornerRadius(48f))
                val bh = size.height * 0.055f
                val topY = size.height * 0.55f
                val shown = engine.blocks.takeLast(10)
                shown.forEachIndexed { i, b ->
                    val y = topY + (shown.size - 1 - i) * bh
                    drawRoundRect(
                        if (i % 2 == 0) palette.accent else Color(0xFFF2B35E),
                        Offset(b.left * size.width, y), Size(b.width * size.width, bh - 3f), CornerRadius(10f),
                    )
                }
                if (!engine.finished) {
                    drawRoundRect(
                        Color(0xFF8FD6A8),
                        Offset(engine.swingX * size.width, topY - bh - 24f), Size(engine.top.width * size.width, bh - 3f), CornerRadius(10f),
                    )
                }
            }
        }
        if (done) {
            ResultCard(stringResource(R.string.stack_result, score), { round++ }, onExit)
        } else {
            Text(stringResource(R.string.stack_hint), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun BalloonScreen(onExit: () -> Unit, modifier: Modifier = Modifier, viewModel: GamesViewModel = hiltViewModel()) {
    var round by remember { mutableIntStateOf(0) }
    val engine = remember(round) { viewModel.newBalloon() }
    var tick by remember { mutableIntStateOf(0) }
    var reported by remember(round) { mutableStateOf(false) }
    @Suppress("UNUSED_EXPRESSION") tick
    LaunchedEffect(tick, engine) {
        if (engine.finished && !reported) { reported = true; viewModel.report(engine.score) }
    }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.balloon_title), style = MaterialTheme.typography.titleLarge)
        if (!engine.finished) {
            Text(
                stringResource(R.string.balloon_status, engine.balloon + 1, engine.balloons, engine.pumps, engine.score),
                style = MaterialTheme.typography.titleMedium,
            )
            val size = (56 + engine.pumps * 16).sp
            val description = stringResource(R.string.balloon_description, engine.pumps)
            Box(Modifier.fillMaxWidth().weight(1f).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
                Text("🎈", fontSize = size)
            }
            when (engine.lastOutcome) {
                BalloonEngine.Outcome.Popped -> Text(stringResource(R.string.balloon_popped), style = MaterialTheme.typography.bodyMedium)
                BalloonEngine.Outcome.Banked -> Text(stringResource(R.string.balloon_banked), style = MaterialTheme.typography.bodyMedium)
                BalloonEngine.Outcome.None -> Text(stringResource(R.string.balloon_hint), style = MaterialTheme.typography.bodyMedium)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigButton(stringResource(R.string.balloon_pump), Modifier.weight(1f), "💨") { engine.pump(); tick++ }
                BigButton(stringResource(R.string.balloon_bank), Modifier.weight(1f), "💰", enabled = engine.pumps > 0) { engine.bank(); tick++ }
            }
        } else {
            ResultCard(stringResource(R.string.balloon_result, engine.score), { round++ }, onExit)
        }
    }
}
