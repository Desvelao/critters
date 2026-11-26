package app.critters.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Loops the synthesized ambient pad while the app is in the foreground and the user has music turned on.
 * Off by default. Call [start] once and keep [setForeground] in step with the process lifecycle.
 */
@Singleton
class AmbientMusic @Inject constructor(
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
) {
    private val foreground = MutableStateFlow(false)
    private var started = false
    private var track: AudioTrack? = null   // only touched from the collector below

    fun setForeground(value: Boolean) { foreground.value = value }

    fun start() {
        if (started) return
        started = true
        scope.launch(Dispatchers.Default) {
            val enabled = settings.settings.map { it.musicEnabled }.distinctUntilChanged()
            val volume = settings.settings.map { it.musicVolume }.distinctUntilChanged()
            combine(enabled, foreground, volume) { on, fg, vol -> Triple(on && fg, vol, Unit) }
                .collect { (playing, vol, _) ->
                    if (playing) {
                        val t = track ?: create()?.also { track = it }
                        t?.setVolume(vol / 100f)
                        if (t != null && t.playState != AudioTrack.PLAYSTATE_PLAYING) t.play()
                    } else {
                        // Releasing frees the ~700 KB buffer while music is off.
                        track?.release()
                        track = null
                    }
                }
        }
    }

    private fun create(): AudioTrack? = runCatching {
        val samples = synthAmbient()
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
            .also {
                it.write(samples, 0, samples.size)
                it.setLoopPoints(0, samples.size, -1)
            }
    }.getOrNull()
}
