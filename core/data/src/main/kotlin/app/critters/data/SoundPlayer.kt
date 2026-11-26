package app.critters.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import app.critters.sim.Sound
import app.critters.sim.SoundEffects
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Plays the synthesized effects, but only when the user has turned sounds on (the default is off). */
@Singleton
class SoundPlayer @Inject constructor(
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
) : SoundEffects {
    override fun play(sound: Sound) {
        scope.launch(Dispatchers.Default) {
            if (!settings.current().soundsEnabled) return@launch
            val samples = synth(sound)
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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
            }.getOrNull() ?: return@launch
            try {
                track.write(samples, 0, samples.size)
                track.play()
                delay(samples.size * 1000L / SAMPLE_RATE + 100)
            } finally {
                track.release()
            }
        }
    }
}
