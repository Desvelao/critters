package app.critters.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.critters.creatures.CreatureSpec
import app.critters.creatures.EarStyle
import app.critters.creatures.Expression
import kotlin.math.PI
import kotlin.math.sin

private val Ink = Color(0xFF4A2B38)
private fun Long.c() = Color(this)

/**
 * Draws a creature from vector parts in a 200x200 design space. Animation is transform-only:
 * a bob, squash and stretch, and periodic blinking.
 */
@Composable
fun CreatureView(
    spec: CreatureSpec,
    expression: Expression,
    description: String,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    /** Change this number to make the critter hop for joy. */
    cheer: Int = 0,
) {
    val still = !animated || rememberReducedMotion()
    val jump = remember { Animatable(0f) }
    LaunchedEffect(cheer) {
        if (cheer > 0 && !still) {
            jump.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
            jump.animateTo(0f, tween(260, easing = LinearOutSlowInEasing))
        }
    }
    val t = rememberInfiniteTransition(label = "creature")
    val bobPhase by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "bob",
    )
    val blinkPhase by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart), label = "blink",
    )
    val wave = if (!still) sin(bobPhase * 2 * PI).toFloat() else 0f
    val sleepy = expression == Expression.Sleepy
    val bob = wave * (if (sleepy) 2f else 5f) - jump.value * 22f
    val squash = 1f + wave * 0.03f
    val blinking = !still && blinkPhase > 0.95f && expression == Expression.Happy

    Canvas(modifier.aspectRatio(1f).semantics { contentDescription = description }) {
        val s = size.width / 200f
        scale(s, s, pivot = Offset.Zero) {
            drawCreature(spec, expression, bob, squash, blinking)
        }
    }
}

private fun DrawScope.drawCreature(spec: CreatureSpec, e: Expression, bob: Float, squash: Float, blinking: Boolean) {
    val cx = 100f
    val bodyW = 64f * spec.wide * (2f - squash)
    val bodyH = 58f * squash
    val cy = 118f + bob
    // ground shadow
    drawOval(Color(0x22000000), Offset(cx - 52f * spec.wide, 172f), Size(104f * spec.wide, 14f))
    if (spec.tail) {
        drawCircle(spec.body.c(), 14f, Offset(cx + bodyW - 4f, cy + 22f))
    }
    drawEars(spec, cx, cy, bodyW, bodyH)
    drawOval(spec.body.c(), Offset(cx - bodyW, cy - bodyH), Size(bodyW * 2, bodyH * 2))
    drawOval(spec.belly.c(), Offset(cx - bodyW * 0.55f, cy - bodyH * 0.05f), Size(bodyW * 1.1f, bodyH * 0.95f))
    // blush
    val blush = spec.blush.c().copy(alpha = 0.55f)
    drawOval(blush, Offset(cx - bodyW * 0.78f, cy + 2f), Size(20f, 12f))
    drawOval(blush, Offset(cx + bodyW * 0.78f - 20f, cy + 2f), Size(20f, 12f))
    drawFace(e, cx, cy - 6f, blinking)
}

private fun DrawScope.drawEars(spec: CreatureSpec, cx: Float, cy: Float, bw: Float, bh: Float) {
    val ear = spec.earColor.c()
    val inner = spec.blush.c().copy(alpha = 0.5f)
    val top = cy - bh
    when (spec.ears) {
        EarStyle.None -> Unit
        EarStyle.Round -> {
            drawCircle(ear, 20f, Offset(cx - bw * 0.62f, top + 8f))
            drawCircle(ear, 20f, Offset(cx + bw * 0.62f, top + 8f))
            drawCircle(inner, 10f, Offset(cx - bw * 0.62f, top + 10f))
            drawCircle(inner, 10f, Offset(cx + bw * 0.62f, top + 10f))
        }
        EarStyle.Pointy -> for (dir in listOf(-1f, 1f)) {
            val p = Path().apply {
                moveTo(cx + dir * bw * 0.25f, top + 8f)
                lineTo(cx + dir * bw * 0.75f, top - 26f)
                lineTo(cx + dir * bw * 0.78f, top + 22f)
                close()
            }
            drawPath(p, ear)
        }
        EarStyle.Long -> for (dir in listOf(-1f, 1f)) {
            drawOval(ear, Offset(cx + dir * bw * 0.45f - 12f, top - 52f), Size(24f, 70f))
            drawOval(inner, Offset(cx + dir * bw * 0.45f - 6f, top - 40f), Size(12f, 46f))
        }
        EarStyle.Cloud -> {
            drawCircle(ear, 22f, Offset(cx - 26f, top + 4f))
            drawCircle(ear, 26f, Offset(cx, top - 6f))
            drawCircle(ear, 22f, Offset(cx + 26f, top + 4f))
        }
        EarStyle.Horns -> for (dir in listOf(-1f, 1f)) {
            val p = Path().apply {
                moveTo(cx + dir * bw * 0.35f - 8f, top + 10f)
                lineTo(cx + dir * bw * 0.55f, top - 28f)
                lineTo(cx + dir * bw * 0.35f + 12f, top + 12f)
                close()
            }
            drawPath(p, ear)
        }
        EarStyle.Frog -> {
            drawCircle(ear, 22f, Offset(cx - bw * 0.5f, top + 4f))
            drawCircle(ear, 22f, Offset(cx + bw * 0.5f, top + 4f))
            drawCircle(Color.White, 15f, Offset(cx - bw * 0.5f, top + 4f))
            drawCircle(Color.White, 15f, Offset(cx + bw * 0.5f, top + 4f))
            drawCircle(Ink, 7f, Offset(cx - bw * 0.5f, top + 4f))
            drawCircle(Ink, 7f, Offset(cx + bw * 0.5f, top + 4f))
        }
    }
}

private fun DrawScope.drawFace(e: Expression, cx: Float, cy: Float, blinking: Boolean) {
    val lx = cx - 24f
    val rx = cx + 24f
    val stroke = Stroke(width = 4.5f, cap = StrokeCap.Round)
    when (e) {
        Expression.Happy -> if (blinking) {
            drawLine(Ink, Offset(lx - 7f, cy), Offset(lx + 7f, cy), 4.5f, StrokeCap.Round)
            drawLine(Ink, Offset(rx - 7f, cy), Offset(rx + 7f, cy), 4.5f, StrokeCap.Round)
        } else {
            for (x in listOf(lx, rx)) {
                drawCircle(Ink, 8f, Offset(x, cy))
                drawCircle(Color.White, 2.8f, Offset(x + 2.5f, cy - 3f))
            }
        }
        Expression.Sleepy -> for (x in listOf(lx, rx)) {
            drawArc(Ink, 20f, 140f, false, Offset(x - 8f, cy - 8f), Size(16f, 14f), style = stroke)
        }
        Expression.Sad -> for ((x, dir) in listOf(lx to 1f, rx to -1f)) {
            drawCircle(Ink, 7.5f, Offset(x, cy + 2f))
            drawCircle(Color.White, 2.5f, Offset(x + 2f, cy - 1f))
            drawLine(Ink, Offset(x - 8f * dir, cy - 12f), Offset(x + 8f * dir, cy - 8f), 3.5f, StrokeCap.Round)
        }
        Expression.Eating -> for (x in listOf(lx, rx)) {
            drawArc(Ink, 200f, 140f, false, Offset(x - 8f, cy - 4f), Size(16f, 14f), style = stroke)
        }
        Expression.Sick -> for (x in listOf(lx, rx)) {
            drawLine(Ink, Offset(x - 6f, cy - 6f), Offset(x + 6f, cy + 6f), 4f, StrokeCap.Round)
            drawLine(Ink, Offset(x - 6f, cy + 6f), Offset(x + 6f, cy - 6f), 4f, StrokeCap.Round)
        }
    }
    val my = cy + 22f
    when (e) {
        Expression.Happy -> drawArc(Ink, 20f, 140f, false, Offset(cx - 10f, my - 8f), Size(20f, 14f), style = stroke)
        Expression.Sleepy -> drawOval(Ink, Offset(cx - 4f, my - 2f), Size(8f, 7f))
        Expression.Sad -> drawArc(Ink, 200f, 140f, false, Offset(cx - 9f, my), Size(18f, 12f), style = stroke)
        Expression.Eating -> {
            drawOval(Ink, Offset(cx - 9f, my - 6f), Size(18f, 16f))
            drawOval(Color(0xFFFF8FA8), Offset(cx - 5f, my + 2f), Size(10f, 6f))
        }
        Expression.Sick -> {
            val p = Path().apply {
                moveTo(cx - 12f, my)
                lineTo(cx - 6f, my - 4f)
                lineTo(cx, my + 2f)
                lineTo(cx + 6f, my - 4f)
                lineTo(cx + 12f, my)
            }
            drawPath(p, Ink, style = stroke)
        }
    }
}
