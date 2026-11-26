package app.critters.flavor

import app.critters.R
import app.critters.data.RuleSetProvider
import app.critters.home.HomeAction
import app.critters.home.HomeConfig
import app.critters.home.HomeTab
import app.critters.home.TodayCard
import app.critters.sim.LifeRules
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
    fun edition(): app.critters.data.EditionKind = app.critters.data.EditionKind("life")

    private val rules = LifeRules()

    @Provides @Singleton
    fun rules(): RuleSetProvider = RuleSetProvider { rules }

    @Provides @Singleton
    fun homeConfig(): HomeConfig = HomeConfig(
        actions = listOf(
            HomeAction.Dispatch("drink", R.string.action_drink, "💧") { PetEvent.WaterLogged(it) },
            HomeAction.Navigate("focus", R.string.action_focus, "📚", "focus"),
            HomeAction.Navigate("mood", R.string.action_mood, "🙂", "mood"),
            HomeAction.Navigate("breathe", R.string.action_breathe, "🌬", "breathe"),
        ),
        tabs = listOf(
            HomeTab("home", R.string.tab_home, "🏠"),
            HomeTab("journal", R.string.tab_journal, "📓"),
            HomeTab("routines", R.string.tab_routines, "🏷"),
            HomeTab("dex", R.string.tab_dex, "📖"),
        ),
        todayCards = listOf(
            TodayCard(R.string.today_water, "💧") { "${it.todayWater}" },
            TodayCard(R.string.today_focus, "📚") { "${it.todayFocus} min" },
            TodayCard(R.string.today_mood, "🙂") { "${it.todayMood}" },
        ),
    )
}
