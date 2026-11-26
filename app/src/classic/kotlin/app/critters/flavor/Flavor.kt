package app.critters.flavor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import app.critters.data.BuyResult
import app.critters.data.ShopRepository
import app.critters.sim.Shop
import app.critters.sim.ShopItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import app.critters.R
import app.critters.data.PetRepository
import app.critters.data.SettingsRepository
import app.critters.minigames.GamesScreen
import app.critters.minigames.BalloonScreen
import app.critters.minigames.BubblePopScreen
import app.critters.minigames.FeedSortScreen
import app.critters.minigames.SimonScreen
import app.critters.minigames.HopAlongScreen
import app.critters.minigames.MemoryScreen
import app.critters.minigames.MoodMatchScreen
import app.critters.minigames.NumberNibbleScreen
import app.critters.minigames.PeekabooScreen
import app.critters.minigames.StackScreen
import app.critters.minigames.SnackCatchScreen
import app.critters.sim.FoodId
import app.critters.sim.FoodReaction
import app.critters.sim.Foods
import app.critters.sim.PetEvent
import app.critters.sim.Species
import app.critters.sim.SpeciesInfo
import app.critters.ui.BigButton
import app.critters.ui.ChoiceChip
import app.critters.ui.KawaiiCard
import app.critters.ui.displayName
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Clock
import app.critters.ui.KawaiiPalette
import app.critters.ui.Palettes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

val FlavorPalette: KawaiiPalette = Palettes.Classic

fun NavGraphBuilder.flavorDestinations(nav: NavController) {
    composable("games") { GamesScreen(onPlay = { nav.navigate(it.route) }) }
    val exit = { nav.popBackStack(); Unit }
    composable("snackcatch") { SnackCatchScreen(onExit = exit) }
    composable("memory") { MemoryScreen(onExit = exit) }
    composable("bubbles") { BubblePopScreen(onExit = exit) }
    composable("feedsort") { FeedSortScreen(onExit = exit) }
    composable("simon") { SimonScreen(onExit = exit) }
    composable("hopalong") { HopAlongScreen(onExit = exit) }
    composable("moodmatch") { MoodMatchScreen(onExit = exit) }
    composable("peekaboo") { PeekabooScreen(onExit = exit) }
    composable("stack") { StackScreen(onExit = exit) }
    composable("balloon") { BalloonScreen(onExit = exit) }
    composable("nibble") { NumberNibbleScreen(onExit = exit) }
    composable("shop") { ShopScreen() }
    composable("feed") { FeedScreen(onDone = { nav.popBackStack() }) }
}

@HiltViewModel
class ShopViewModel @Inject constructor(pets: PetRepository, private val shop: ShopRepository) : ViewModel() {
    val coins: StateFlow<Int> = pets.pet.map { it?.coins ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val owned: StateFlow<Map<String, Boolean>> = shop.owned.map { list -> list.associate { it.item.id to it.placed } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _message = MutableStateFlow<BuyResult?>(null)
    val message: StateFlow<BuyResult?> = _message

    fun buy(item: ShopItem) {
        viewModelScope.launch { _message.value = shop.buy(item) }
    }

    fun toggle(item: ShopItem) {
        viewModelScope.launch { shop.toggle(item) }
    }
}

@Composable
private fun itemName(id: String): String = stringResource(
    when (id) {
        "wall_sky" -> R.string.item_wall_sky
        "wall_meadow" -> R.string.item_wall_meadow
        "wall_sunset" -> R.string.item_wall_sunset
        "wall_night" -> R.string.item_wall_night
        "decor_plant" -> R.string.item_decor_plant
        "decor_balloon" -> R.string.item_decor_balloon
        "decor_books" -> R.string.item_decor_books
        "decor_lamp" -> R.string.item_decor_lamp
        "decor_teddy" -> R.string.item_decor_teddy
        else -> R.string.item_decor_flowers
    },
)

@Composable
private fun ShopScreen(viewModel: ShopViewModel = hiltViewModel()) {
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val owned by viewModel.owned.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.shop_title), style = MaterialTheme.typography.titleLarge)
        Text("🪙  " + stringResource(R.string.shop_coins, coins), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.shop_hint), style = MaterialTheme.typography.bodyMedium)
        when (message) {
            BuyResult.NotEnoughCoins -> Text(stringResource(R.string.shop_need_coins), style = MaterialTheme.typography.bodyMedium)
            BuyResult.Bought -> Text(stringResource(R.string.shop_bought), style = MaterialTheme.typography.bodyMedium)
            else -> Unit
        }
        Shop.items.forEach { item ->
            val placed = owned[item.id]
            KawaiiCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(item.emoji, style = MaterialTheme.typography.headlineMedium)
                    Column(Modifier.weight(1f)) {
                        Text(itemName(item.id), style = MaterialTheme.typography.titleMedium)
                        if (placed == true) Text(stringResource(R.string.shop_placed), style = MaterialTheme.typography.labelSmall)
                    }
                    when (placed) {
                        null -> BigButton(stringResource(R.string.shop_buy, item.cost), enabled = coins >= item.cost) { viewModel.buy(item) }
                        true -> BigButton(stringResource(R.string.shop_remove)) { viewModel.toggle(item) }
                        false -> BigButton(stringResource(R.string.shop_place)) { viewModel.toggle(item) }
                    }
                }
            }
        }
    }
}

@HiltViewModel
class ClassicSettingsViewModel @Inject constructor(private val repository: SettingsRepository) : ViewModel() {
    val deathMode: StateFlow<String> = repository.settings.map { it.deathMode }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "Off")

    val difficulty: StateFlow<String> = repository.settings.map { it.difficulty }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "Normal")
    val vacation: StateFlow<Boolean> = repository.settings.map { it.vacation }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun set(mode: String) {
        viewModelScope.launch { repository.setDeathMode(mode) }
    }

    fun setDifficulty(value: String) {
        viewModelScope.launch { repository.setDifficulty(value) }
    }

    fun setVacation(on: Boolean) {
        viewModelScope.launch { repository.setVacation(on) }
    }
}

/** Short list of options shown as one row of equal-width chips. */
@Composable
private fun ChoiceRow(options: List<Pair<String, Int>>, current: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            ChoiceChip(stringResource(label), current == value, Modifier.weight(1f).fillMaxHeight()) { onSelect(value) }
        }
    }
}

/** The settings worth choosing on first launch: how forgiving the game is. */
@Composable
fun FlavorOnboardingSettings(viewModel: ClassicSettingsViewModel = hiltViewModel()) {
    val mode by viewModel.deathMode.collectAsStateWithLifecycle()
    val difficulty by viewModel.difficulty.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.difficulty_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.difficulty_hint), style = MaterialTheme.typography.bodyMedium)
        ChoiceRow(
            listOf("Easy" to R.string.difficulty_easy, "Normal" to R.string.difficulty_normal, "Hard" to R.string.difficulty_hard),
            difficulty, viewModel::setDifficulty,
        )
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.death_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.death_hint), style = MaterialTheme.typography.bodyMedium)
        ChoiceRow(
            listOf("Off" to R.string.death_off, "RunsAway" to R.string.death_runs_away, "Dies" to R.string.death_dies),
            mode, viewModel::set,
        )
    }
}

@Composable
fun FlavorSettings(viewModel: ClassicSettingsViewModel = hiltViewModel()) {
    val mode by viewModel.deathMode.collectAsStateWithLifecycle()
    val difficulty by viewModel.difficulty.collectAsStateWithLifecycle()
    val vacation by viewModel.vacation.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.vacation_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.vacation_hint), style = MaterialTheme.typography.bodyMedium)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(vacation, role = Role.Switch, onValueChange = viewModel::setVacation),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.vacation_title), Modifier.weight(1f))
            Switch(checked = vacation, onCheckedChange = null)
        }
        Text(stringResource(R.string.difficulty_title), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.difficulty_hint), style = MaterialTheme.typography.bodyMedium)
        ChoiceRow(
            listOf("Easy" to R.string.difficulty_easy, "Normal" to R.string.difficulty_normal, "Hard" to R.string.difficulty_hard),
            difficulty, viewModel::setDifficulty,
        )
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.death_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.death_hint), style = MaterialTheme.typography.bodyMedium)
        ChoiceRow(
            listOf("Off" to R.string.death_off, "RunsAway" to R.string.death_runs_away, "Dies" to R.string.death_dies),
            mode, viewModel::set,
        )
    }
}

data class FeedResult(val species: Species, val reaction: FoodReaction)

@HiltViewModel
class FeedViewModel @Inject constructor(private val pets: PetRepository, private val clock: Clock) : ViewModel() {
    private val _last = MutableStateFlow<FeedResult?>(null)
    val last: StateFlow<FeedResult?> = _last

    fun feed(food: FoodId) {
        viewModelScope.launch {
            val before = pets.refresh()
            pets.dispatch(PetEvent.Fed(food, clock.instant()))
            _last.value = FeedResult(before.species, SpeciesInfo.reactionTo(before.species, food))
        }
    }
}

private val foodEmoji = mapOf(Foods.rice to "🍙", Foods.berry to "🍓", Foods.cake to "🍰", Foods.veggie to "🥕")

@Composable
private fun foodName(food: FoodId): String = stringResource(
    when (food) {
        Foods.rice -> R.string.food_rice
        Foods.berry -> R.string.food_berry
        Foods.cake -> R.string.food_cake
        else -> R.string.food_veggie
    },
)

@Composable
private fun FeedScreen(onDone: () -> Unit, viewModel: FeedViewModel = hiltViewModel()) {
    val last by viewModel.last.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.feed_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.feed_hint), style = MaterialTheme.typography.bodyMedium)
        Foods.all.forEach { food ->
            BigButton(foodName(food), Modifier.fillMaxWidth(), foodEmoji[food]) { viewModel.feed(food) }
        }
        last?.let { r ->
            KawaiiCard(Modifier.fillMaxWidth()) {
                val name = r.species.displayName()
                Text(
                    stringResource(
                        when (r.reaction) {
                            FoodReaction.Loved -> R.string.feed_loved
                            FoodReaction.Fine -> R.string.feed_fine
                            FoodReaction.Disliked -> R.string.feed_disliked
                        },
                        name,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        BigButton(stringResource(R.string.feed_done), Modifier.fillMaxWidth(), onClick = onDone)
    }
}
