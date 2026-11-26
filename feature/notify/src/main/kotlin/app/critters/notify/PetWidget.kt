package app.critters.notify

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.appwidget.updateAll
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import app.critters.sim.PetState
import app.critters.ui.nameRes
import app.critters.sim.Stage
import androidx.compose.ui.graphics.Color
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors

private val Ink = ColorProvider(day = Color(0xFF4A2B38), night = Color(0xFF4A2B38))
private val Card = ColorProvider(day = Color(0xFFFFF3F6), night = Color(0xFFFFF3F6))

/** Face emoji for the widget; the full vector creature only lives inside the app. */
internal fun widgetFace(s: PetState): String = when {
    s.gone != null -> "👋"
    s.stage == Stage.Egg -> "🥚"
    s.sick -> "🤒"
    s.asleep -> "😴"
    s.lowestStat < 30f -> "🥺"
    else -> "😊"
}

class PetWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val ep = EntryPointAccessors.fromApplication(context, NotifyEntryPoint::class.java)
        val state = runCatching { ep.pets().refresh() }.getOrNull()
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        provideContent { Content(context, state, launch) }
    }

    @Composable
    private fun Content(context: Context, s: PetState?, launch: Intent?) {
        val open = if (launch != null) GlanceModifier.clickable(actionStartActivity(launch)) else GlanceModifier
        Column(
            modifier = open.fillMaxSize().background(Card).cornerRadius(24.dp).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (s == null) {
                Text(context.getString(R.string.widget_unavailable), style = TextStyle(color = Ink, fontSize = 14.sp))
                return@Column
            }
            Text(widgetFace(s), style = TextStyle(fontSize = 34.sp))
            val title = if (s.stage == Stage.Egg) context.getString(R.string.widget_egg) else context.getString(s.species.nameRes())
            Text(title, style = TextStyle(color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold))
            if (s.gone != null) {
                Text(context.getString(R.string.widget_gone), style = TextStyle(color = Ink, fontSize = 12.sp))
            } else if (s.stage != Stage.Egg) {
                Row(horizontalAlignment = Alignment.CenterHorizontally) {
                    val stats = context.getString(
                        R.string.widget_stats_description,
                        s.hunger.toInt(), s.happiness.toInt(), s.energy.toInt(), s.hygiene.toInt(),
                    )
                    Text(
                        "🍙 ${s.hunger.toInt()}   💗 ${s.happiness.toInt()}   ⚡ ${s.energy.toInt()}   🛁 ${s.hygiene.toInt()}",
                        modifier = GlanceModifier.semantics { contentDescription = stats },
                        style = TextStyle(color = Ink, fontSize = 12.sp),
                    )
                }
            }
        }
    }
}

class PetWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PetWidget()
}

suspend fun refreshPetWidgets(context: Context) = PetWidget().updateAll(context)
