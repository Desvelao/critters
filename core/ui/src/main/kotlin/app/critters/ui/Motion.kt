package app.critters.ui

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import app.critters.sim.NoSound
import app.critters.sim.SoundEffects

/** Sound effects for the current screen; silent unless the app provides a real player. */
val LocalSounds = staticCompositionLocalOf<SoundEffects> { NoSound }

/**
 * True when the user turned animations off in the system settings (Remove animations / animation
 * scale 0). Every decorative animation checks this and stays still.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        runCatching { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
    }
}
