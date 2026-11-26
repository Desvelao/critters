package app.critters.signals

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.critters.data.PetRepository
import app.critters.notify.NotificationScheduler
import app.critters.notify.PomodoroPlan
import app.critters.notify.pomodoroAt
import app.critters.sim.PetEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

const val MAX_FOCUS_MINUTES = 240L

/** Whole minutes between [start] and [now], capped so a forgotten session cannot run away. */
fun focusMinutes(start: Instant, now: Instant): Int =
    Duration.between(start, now).toMinutes().coerceIn(0, MAX_FOCUS_MINUTES).toInt()

sealed interface FocusUi {
    data object Idle : FocusUi
    data class Active(val startedAt: Instant) : FocusUi
    data class Pomodoro(val startedAt: Instant) : FocusUi
    data class Result(val minutes: Int) : FocusUi
}

/**
 * A focus session is a start time kept on disk. The pet studies while the phone is down; coming
 * back to the app (or process restart) only wakes it up and counts the time, with no penalty.
 */
@HiltViewModel
class FocusViewModel @Inject constructor(
    private val store: DataStore<Preferences>,
    private val pets: PetRepository,
    private val clock: Clock,
    private val scheduler: NotificationScheduler,
) : ViewModel() {
    private val _ui = MutableStateFlow<FocusUi>(FocusUi.Idle)
    val ui: StateFlow<FocusUi> = _ui

    private var away = false
    private val _plan = MutableStateFlow(PomodoroPlan())
    private val plan get() = _plan.value

    /** The pomodoro lengths used for the next (or running) session. Defaults are the classic 25/5/15 x 4. */
    val pomodoroPlan: StateFlow<PomodoroPlan> = _plan

    // Rounds already rewarded in the running pomodoro. Updated synchronously so ticks cannot reward twice.
    private var rewarded = 0

    init {
        viewModelScope.launch {
            val prefs = store.data.first()
            _plan.value = PomodoroPlan(
                prefs[PLAN_FOCUS] ?: 25,
                prefs[PLAN_SHORT] ?: 5,
                prefs[PLAN_LONG] ?: 15,
                prefs[PLAN_ROUNDS] ?: 4,
            ).sanitized()
            val started = prefs[KEY] ?: 0L
            val pomodoro = prefs[POMODORO_KEY] ?: 0L
            if (started > 0L) {
                conclude(Instant.ofEpochMilli(started))
            } else if (pomodoro > 0L) {
                // A pomodoro keeps running while the app is closed: pick it up again.
                rewarded = prefs[POMODORO_REWARDED_KEY] ?: 0
                _ui.value = FocusUi.Pomodoro(Instant.ofEpochMilli(pomodoro))
                syncPomodoro()
            }
        }
    }

    fun now(): Instant = clock.instant()

    fun start() {
        viewModelScope.launch {
            val now = clock.instant()
            store.edit { it[KEY] = now.toEpochMilli() }
            away = false
            _ui.value = FocusUi.Active(now)
        }
    }

    /** Only changes while idle; a running session keeps its lengths. */
    fun setPlan(new: PomodoroPlan) {
        if (_ui.value !is FocusUi.Idle) return
        val clean = new.sanitized()
        _plan.value = clean
        viewModelScope.launch {
            store.edit {
                it[PLAN_FOCUS] = clean.focus
                it[PLAN_SHORT] = clean.shortBreak
                it[PLAN_LONG] = clean.longBreak
                it[PLAN_ROUNDS] = clean.rounds
            }
        }
    }

    fun startPomodoro() {
        viewModelScope.launch {
            val now = clock.instant()
            rewarded = 0
            store.edit {
                it[POMODORO_KEY] = now.toEpochMilli()
                it[POMODORO_REWARDED_KEY] = 0
            }
            away = false
            _ui.value = FocusUi.Pomodoro(now)
            scheduler.schedulePomodoro(now, plan)
        }
    }

    /** Rewards focus rounds finished since the last call, and ends the session once it hits the time cap. */
    fun syncPomodoro() {
        val state = _ui.value as? FocusUi.Pomodoro ?: return
        val now = clock.instant()
        val position = pomodoroAt(state.startedAt, now, plan)
        val fresh = position.completedRounds - rewarded
        if (fresh > 0) {
            rewarded = position.completedRounds
            viewModelScope.launch {
                store.edit { it[POMODORO_REWARDED_KEY] = position.completedRounds }
                repeat(fresh) { pets.dispatch(PetEvent.FocusCompleted(plan.focus, now)) }
            }
        }
        if (position.finished) stopPomodoro()
    }

    fun stopPomodoro() {
        if (_ui.value !is FocusUi.Pomodoro) return
        val state = _ui.value as FocusUi.Pomodoro
        // Rewards any round finished since the last tick; a round in progress is not rewarded.
        val position = pomodoroAt(state.startedAt, clock.instant(), plan)
        val fresh = position.completedRounds - rewarded
        val total = position.completedRounds
        rewarded = total
        _ui.value = FocusUi.Result(total * plan.focus)
        viewModelScope.launch {
            store.edit {
                it.remove(POMODORO_KEY)
                it.remove(POMODORO_REWARDED_KEY)
            }
            scheduler.cancelPomodoro()
            val now = clock.instant()
            repeat(fresh.coerceAtLeast(0)) { pets.dispatch(PetEvent.FocusCompleted(plan.focus, now)) }
        }
    }

    fun wake() {
        (_ui.value as? FocusUi.Active)?.let { viewModelScope.launch { conclude(it.startedAt) } }
    }

    fun onAway() {
        away = true
    }

    fun onBack() {
        syncPomodoro()
        if (away) {
            away = false
            wake()
        }
    }

    fun reset() {
        _ui.value = FocusUi.Idle
    }

    private suspend fun conclude(startedAt: Instant) {
        val now = clock.instant()
        val minutes = focusMinutes(startedAt, now)
        store.edit { it.remove(KEY) }
        if (minutes >= 1) pets.dispatch(PetEvent.FocusCompleted(minutes, now))
        _ui.value = FocusUi.Result(minutes)
    }

    private companion object {
        val KEY = longPreferencesKey("focus_started_at")
        val PLAN_FOCUS = intPreferencesKey("pomodoro_focus")
        val PLAN_SHORT = intPreferencesKey("pomodoro_short")
        val PLAN_LONG = intPreferencesKey("pomodoro_long")
        val PLAN_ROUNDS = intPreferencesKey("pomodoro_rounds")
        val POMODORO_KEY = longPreferencesKey("pomodoro_started_at")
        val POMODORO_REWARDED_KEY = intPreferencesKey("pomodoro_rewarded")
    }
}
