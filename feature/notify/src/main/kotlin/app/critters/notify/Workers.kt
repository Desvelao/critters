package app.critters.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import app.critters.data.PetRepository
import app.critters.data.RuleSetProvider
import app.critters.data.SettingsRepository
import app.critters.data.inDnd
import app.critters.sim.Stage
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.time.Duration
import java.time.Instant

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotifyEntryPoint {
    fun pets(): PetRepository
    fun settings(): SettingsRepository
    fun rules(): RuleSetProvider
    fun clock(): Clock
    fun scheduler(): NotificationScheduler
}

private fun Context.entry() = EntryPointAccessors.fromApplication(this, NotifyEntryPoint::class.java)

/** Fires at the predicted moment a need drops low, unless it is do-not-disturb time. */
class AttentionWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ep = applicationContext.entry()
        val settings = ep.settings().current()
        if (!settings.notificationsEnabled) return Result.success()
        val state = ep.pets().refresh()
        if (state.gone == null && !state.asleep && state.stage != Stage.Egg && state.lowestStat >= ATTENTION_LINE) {
            // The estimate was early (rounding, or rules changed): predict again instead of going quiet.
            ep.scheduler().rescheduleFromState()
            return Result.success()
        }
        if (state.gone != null || state.asleep || state.stage == Stage.Egg) return Result.success()
        val now = ep.clock().instant().atZone(ep.clock().zone)
        val minute = now.hour * 60 + now.minute
        if (inDnd(minute, settings.dndStartMinute, settings.dndEndMinute)) {
            // Try again right after the quiet window ends.
            val wait = (settings.dndEndMinute - minute + 24 * 60) % (24 * 60)
            ep.scheduler().scheduleAttentionIn(Duration.ofMinutes(wait.toLong() + 1))
        } else {
            Notifier.postAttention(applicationContext)
        }
        return Result.success()
    }

    companion object {
        const val ATTENTION_LINE = 30f
    }
}

/** The pet yawns at the user's chosen bedtime, then schedules tomorrow's yawn. */
class BedtimeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ep = applicationContext.entry()
        val minute = inputData.getInt(KEY_MINUTE, -1)
        if (minute < 0) return Result.success()
        // A yawn is the user's own chosen reminder, so it is not held back by the quiet window.
        Notifier.postBedtime(applicationContext)
        ep.scheduler().scheduleBedtime(minute)
        return Result.success()
    }

    companion object {
        const val KEY_MINUTE = "minute"
    }
}

/** Tells the user a pomodoro phase just ended, then schedules the next boundary of the same session. */
class PomodoroWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ep = applicationContext.entry()
        val startMillis = inputData.getLong(KEY_START, 0L)
        if (startMillis <= 0L) return Result.success()
        val start = Instant.ofEpochMilli(startMillis)
        val plan = PomodoroPlan(
            inputData.getInt(KEY_FOCUS, 25),
            inputData.getInt(KEY_SHORT, 5),
            inputData.getInt(KEY_LONG, 15),
            inputData.getInt(KEY_ROUNDS, 4),
        ).sanitized()
        val position = pomodoroAt(start, ep.clock().instant(), plan)
        if (position.finished) return Result.success()
        // The user started this timer themselves, so the quiet window does not hold it back.
        Notifier.postPomodoro(applicationContext, position.phase)
        ep.scheduler().schedulePomodoro(start, plan)
        return Result.success()
    }

    companion object {
        const val KEY_START = "start"
        const val KEY_FOCUS = "focus"
        const val KEY_SHORT = "short"
        const val KEY_LONG = "long"
        const val KEY_ROUNDS = "rounds"

        fun input(start: Instant, plan: PomodoroPlan): Data = Data.Builder()
            .putLong(KEY_START, start.toEpochMilli())
            .putInt(KEY_FOCUS, plan.focus)
            .putInt(KEY_SHORT, plan.shortBreak)
            .putInt(KEY_LONG, plan.longBreak)
            .putInt(KEY_ROUNDS, plan.rounds)
            .build()
    }
}
