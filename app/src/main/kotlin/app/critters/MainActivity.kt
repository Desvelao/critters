package app.critters

import android.content.Context
import android.content.Intent
import app.critters.settings.AppLanguage
import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import app.critters.data.IntentHandler
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import app.critters.flavor.FlavorPalette
import app.critters.home.HomeConfig
import app.critters.sim.SoundEffects
import app.critters.ui.KawaiiTheme
import app.critters.ui.LocalSounds
import androidx.compose.runtime.CompositionLocalProvider
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var homeConfig: HomeConfig
    @Inject lateinit var sounds: SoundEffects
    @Inject lateinit var intentHandlers: Set<@JvmSuppressWildcards IntentHandler>

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handle(intent)
        setContent {
            KawaiiTheme(FlavorPalette) {
              CompositionLocalProvider(LocalSounds provides sounds) {
                // The surface fills the whole window (including behind the system bars); only content is inset.
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppRoot(homeConfig)
                }
              }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent) {
        lifecycleScope.launch { intentHandlers.forEach { it.handle(intent) } }
    }
}
