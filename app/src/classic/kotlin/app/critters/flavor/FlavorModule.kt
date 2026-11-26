package app.critters.flavor

import app.critters.R
import app.critters.data.RuleSetProvider
import app.critters.data.SettingsRepository
import app.critters.home.HomeAction
import app.critters.home.HomeConfig
import app.critters.home.HomeTab
import app.critters.sim.ClassicRules
import app.critters.sim.DeathMode
import app.critters.sim.Difficulty
import app.critters.sim.PetEvent
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FlavorModule {
    @Provides @Singleton
    fun edition(): app.critters.data.EditionKind = app.critters.data.EditionKind("classic")

    @Provides @Singleton
    fun rules(settings: SettingsRepository): RuleSetProvider = RuleSetProvider {
        val current = settings.current()
        val mode = runCatching { DeathMode.valueOf(current.deathMode) }.getOrDefault(DeathMode.Off)
        val difficulty = runCatching { Difficulty.valueOf(current.difficulty) }.getOrDefault(Difficulty.Normal)
        ClassicRules(mode, difficulty, paused = current.vacation)
    }

    @Provides @Singleton
    fun homeConfig(): HomeConfig = HomeConfig(
        actions = listOf(
            HomeAction.Navigate("feed", R.string.action_feed, "🍙", "feed"),
            HomeAction.Dispatch("play", R.string.action_play, "⚽") { PetEvent.Played(it) },
            HomeAction.Dispatch("wash", R.string.action_wash, "🛁") { PetEvent.Cleaned(it) },
            HomeAction.Dispatch("sleep", R.string.action_sleep, "🌙") { PetEvent.Slept(it) },
            HomeAction.Dispatch("heal", R.string.action_heal, "💊") { PetEvent.Healed(it) },
        ),
        tabs = listOf(
            HomeTab("home", R.string.tab_home, "🏠"),
            HomeTab("games", R.string.tab_games, "🎮"),
            HomeTab("dex", R.string.tab_dex, "📖"),
            HomeTab("shop", R.string.tab_shop, "🛍"),
        ),
        showPoop = true,
    )
}
