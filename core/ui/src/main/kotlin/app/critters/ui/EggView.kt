package app.critters.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** A gently wobbling egg for the pre-hatch stage. */
@Composable
fun EggView(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "egg")
    val wobble by t.animateFloat(-4f, 4f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "wobble")
    val angle = if (rememberReducedMotion()) 0f else wobble
    val description = stringResource(R.string.egg_description)
    val accent = LocalPalette.current.accent
    Canvas(modifier.aspectRatio(1f).semantics { contentDescription = description }) {
        val s = size.width / 200f
        scale(s, s, pivot = Offset.Zero) {
            drawOval(Color(0x22000000), Offset(50f, 172f), Size(100f, 14f))
            rotate(angle, pivot = Offset(100f, 170f)) {
                drawOval(Color(0xFFFFF8EC), Offset(55f, 44f), Size(90f, 124f))
                drawCircle(accent.copy(alpha = 0.55f), 11f, Offset(84f, 96f))
                drawCircle(accent.copy(alpha = 0.55f), 8f, Offset(118f, 122f))
                drawCircle(accent.copy(alpha = 0.55f), 6f, Offset(100f, 70f))
            }
        }
    }
}
