package app.critters.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun KawaiiCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = LocalPalette.current.card,
        shadowElevation = 2.dp,
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

/** Pill meter. The percentage is also written as text, so color is never the only cue. */
@Composable
fun PillMeter(label: String, value: Float, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val pct = value.coerceIn(0f, 100f)
    val low = pct < 30f
    val fill = if (low) Color(0xFFFFB454) else palette.accent
    val description = stringResource(R.string.meter_description, label, pct.toInt())
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.widthIn(min = 76.dp))
        Box(
            Modifier
                .weight(1f)
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.accentSoft),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(pct / 100f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(fill),
            )
        }
        Text(
            "${pct.toInt()}",
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 28.dp),
        )
    }
}

/** Big, soft, 56dp-high button with an emoji lead. */
@Composable
fun BigButton(
    label: String,
    modifier: Modifier = Modifier,
    emoji: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 56.dp),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = LocalPalette.current.accent,
            contentColor = Color.White,
        ),
    ) {
        if (emoji != null) Text("$emoji  ", style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * A selectable pill for choosing one option from a short list. The selected state uses a filled
 * background, a stronger border and a check mark, so colour is never the only cue.
 */
@Composable
fun ChoiceChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) palette.accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.5.dp, if (selected) palette.accent else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(
                (if (selected) "✓ " else "") + text,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
