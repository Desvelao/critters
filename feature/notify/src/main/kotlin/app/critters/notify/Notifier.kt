package app.critters.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/** Posts the kinds of notification. The app name is read from the app label, never hard-coded. */
object Notifier {
    private const val CHANNEL_CARE = "care"
    private const val CHANNEL_BEDTIME = "bedtime"
    private const val ID_CARE = 1
    private const val ID_BEDTIME = 2
    private const val CHANNEL_POMODORO = "pomodoro"
    private const val ID_POMODORO = 3

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun postAttention(context: Context) =
        post(context, CHANNEL_CARE, R.string.notify_channel_care, ID_CARE, R.string.notify_attention_text)

    fun postBedtime(context: Context) =
        post(context, CHANNEL_BEDTIME, R.string.notify_channel_bedtime, ID_BEDTIME, R.string.notify_bedtime_text)

    /** [phase] is the phase that is starting now. */
    fun postPomodoro(context: Context, phase: PomodoroPhase) = post(
        context, CHANNEL_POMODORO, R.string.notify_channel_pomodoro, ID_POMODORO,
        if (phase == PomodoroPhase.Focus) R.string.notify_pomodoro_focus else R.string.notify_pomodoro_break,
    )

    private fun post(context: Context, channelId: String, channelName: Int, id: Int, text: Int) {
        if (!canPost(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(channelId, context.getString(channelName), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val tap = launch?.let {
            PendingIntent.getActivity(context, id, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val label = context.applicationInfo.loadLabel(context.packageManager)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(label)
            .setContentText(context.getString(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        manager.notify(id, notification)
    }
}
