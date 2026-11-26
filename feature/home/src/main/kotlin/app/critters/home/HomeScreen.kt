package app.critters.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import app.critters.creatures.Creatures
import app.critters.creatures.expressionFor
import app.critters.creatures.Expression
import app.critters.sim.Gone
import app.critters.sim.Season
import app.critters.sim.Sound
import app.critters.sim.VisitCard
import app.critters.sim.PetState
import app.critters.sim.ShopItem
import app.critters.sim.Slot
import app.critters.sim.Stage
import app.critters.sim.StageSchedule
import app.critters.ui.BigButton
import app.critters.ui.LocalSounds
import app.critters.ui.SeasonOverlay
import app.critters.ui.Sparkles
import app.critters.ui.CreatureView
import app.critters.ui.EggView
import app.critters.ui.KawaiiCard
import app.critters.ui.LocalPalette
import app.critters.ui.PillMeter
import app.critters.ui.creatureDescription
import app.critters.ui.displayName
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val pet by viewModel.pet.collectAsStateWithLifecycle()
    val eating by viewModel.eating.collectAsStateWithLifecycle()
    val night by viewModel.night.collectAsStateWithLifecycle()
    val room by viewModel.room.collectAsStateWithLifecycle()
    val visitor by viewModel.visitor.collectAsStateWithLifecycle()
    val season by viewModel.season.collectAsStateWithLifecycle()
    val sounds = LocalSounds.current
    // Celebrate good things: a hop when the critter is cared for, and sparkles when it grows.
    var cheer by remember { mutableIntStateOf(0) }
    var sparkle by remember { mutableIntStateOf(0) }
    var previous by remember { mutableStateOf<PetState?>(null) }
    LaunchedEffect(pet) {
        val now = pet ?: return@LaunchedEffect
        val before = previous
        if (before != null) {
            when {
                before.stage != now.stage && now.gone == null -> { sparkle++; sounds.play(Sound.Hatch) }
                now.happiness - before.happiness > 1f || now.hunger - before.hunger > 1f ||
                    now.hygiene - before.hygiene > 1f -> { cheer++; sounds.play(Sound.Happy) }
            }
        }
        previous = now
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                viewModel.refresh()
                delay(60_000)
            }
        }
    }
    val state = pet ?: return Box(modifier.fillMaxSize())
    val config = viewModel.config

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Header(state, onOpenSettings)
        Scene(state, eating, night, config.showPoop, room, cheer, sparkle, season, visitor)
        val gone = state.gone
        if (gone != null) {
            KawaiiCard(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(if (gone == Gone.Died) R.string.home_gone_died else R.string.home_gone_ran_away),
                    style = MaterialTheme.typography.titleMedium,
                )
                BigButton(stringResource(R.string.home_new_egg), Modifier.fillMaxWidth().padding(top = 12.dp), "🥚") {
                    viewModel.newEgg()
                }
            }
            return@Column
        }
        if (state.stage == Stage.Egg) {
            Text(stringResource(R.string.home_egg_hint), style = MaterialTheme.typography.bodyMedium)
        } else {
            Meters(state)
        }
        if (config.todayCards.isNotEmpty() && state.stage != Stage.Egg) {
            Text(stringResource(R.string.home_today), style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                config.todayCards.forEach { card ->
                    KawaiiCard(Modifier.weight(1f)) {
                        Text(card.emoji, style = MaterialTheme.typography.titleLarge)
                        Text(card.value(state), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(card.label), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        Actions(config, enabled = state.stage != Stage.Egg, viewModel, onNavigate)
    }
}

@Composable
private fun Header(state: PetState, onOpenSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                if (state.stage == Stage.Egg) state.stage.displayName() else state.species.displayName(),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                "${state.stage.displayName()} · " +
                    stringResource(R.string.home_day, (state.ageMinutes / StageSchedule.DAY).toInt() + 1),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalPalette.current.inkSoft,
            )
        }
        TextButton(onClick = onOpenSettings, modifier = Modifier.size(width = 56.dp, height = 56.dp)) {
            val settingsLabel = stringResource(R.string.home_settings)
            Text("⚙", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics {
                contentDescription = settingsLabel
            })
        }
    }
}

@Composable
private fun Scene(
    state: PetState,
    eating: Boolean,
    night: Boolean,
    showPoop: Boolean,
    room: List<ShopItem>,
    cheer: Int,
    sparkle: Int,
    season: Season,
    visitor: VisitCard?,
) {
    val palette = LocalPalette.current
    val wallpaper = room.firstOrNull { it.slot == Slot.Wallpaper }
    val sky = when {
        night || state.asleep -> palette.night
        wallpaper != null -> androidx.compose.ui.graphics.Color(wallpaper.color)
        else -> palette.accentSoft
    }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(36.dp))
            .background(sky)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (!night && !state.asleep) SeasonOverlay(season, Modifier.matchParentSize())
        if (state.stage == Stage.Egg) {
            EggView(Modifier.size(220.dp))
        } else {
            val expression = expressionFor(state, eating)
            CreatureView(
                Creatures.of(state.species),
                expression,
                creatureDescription(state.species, expression),
                Modifier.size(240.dp),
                cheer = cheer,
            )
        }
        Sparkles(sparkle, Modifier.matchParentSize())
        visitor?.let { v ->
            val visiting = stringResource(R.string.home_visitor, v.species.displayName())
            CreatureView(
                Creatures.of(v.species),
                Expression.Happy,
                visiting,
                Modifier.align(Alignment.CenterEnd).size(84.dp),
            )
        }
        Row(Modifier.align(Alignment.TopStart), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (state.asleep) Text("💤 " + stringResource(R.string.home_sleeping), color = androidx.compose.ui.graphics.Color.White)
            if (state.sick) Text("🤒 " + stringResource(R.string.home_sick))
        }
        val decor = room.filter { it.slot == Slot.Decor }
        if (decor.isNotEmpty()) {
            Row(Modifier.align(Alignment.BottomStart), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                decor.forEach { Text(it.emoji, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { contentDescription = "" }) }
            }
        }
        if (showPoop && state.poop > 0) {
            val mess = stringResource(R.string.home_poop, state.poop)
            Text(
                "💩".repeat(state.poop),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .semantics { contentDescription = mess },
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@Composable
private fun Meters(state: PetState) {
    KawaiiCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillMeter(stringResource(R.string.home_stat_fullness), state.hunger)
            PillMeter(stringResource(R.string.home_stat_happiness), state.happiness)
            PillMeter(stringResource(R.string.home_stat_energy), state.energy)
            PillMeter(stringResource(R.string.home_stat_hygiene), state.hygiene)
            PillMeter(stringResource(R.string.home_stat_health), state.health)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Actions(
    config: HomeConfig,
    enabled: Boolean,
    viewModel: HomeViewModel,
    onNavigate: (String) -> Unit,
) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        maxItemsInEachRow = 2,
    ) {
        config.actions.forEach { action ->
            BigButton(
                stringResource(action.label),
                Modifier.weight(1f),
                action.emoji,
                enabled,
            ) {
                when (action) {
                    is HomeAction.Dispatch -> viewModel.perform(action)
                    is HomeAction.Navigate -> onNavigate(action.route)
                }
            }
        }
    }
}
