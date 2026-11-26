package app.critters.dex

import androidx.compose.foundation.layout.Arrangement
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.critters.data.InviteResult
import app.critters.ui.BigButton
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.critters.creatures.Creatures
import app.critters.creatures.Expression
import app.critters.sim.Species
import app.critters.ui.CreatureView
import app.critters.ui.KawaiiCard
import app.critters.ui.creatureDescription
import app.critters.ui.displayName
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy

@Composable
fun DexScreen(modifier: Modifier = Modifier, viewModel: DexViewModel = hiltViewModel()) {
    val discovered by viewModel.discovered.collectAsStateWithLifecycle()
    val myCode by viewModel.myCode.collectAsStateWithLifecycle()
    val invite by viewModel.invite.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.dex_title), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.dex_progress, discovered.size, Species.entries.size),
            style = MaterialTheme.typography.bodyMedium,
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(Species.entries) { species -> DexCell(species, species in discovered) }
            item(span = { GridItemSpan(maxLineSpan) }) { VisitCardSection(myCode, invite, viewModel::invite, viewModel::clearInvite) }
        }
    }
}

@Composable
private fun DexCell(species: Species, known: Boolean) {
    KawaiiCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (known) {
                CreatureView(
                    Creatures.of(species),
                    Expression.Happy,
                    creatureDescription(species, Expression.Happy),
                    Modifier.fillMaxWidth(),
                    animated = false,
                )
                Text(species.displayName(), style = MaterialTheme.typography.titleMedium)
            } else {
                val hidden = stringResource(R.string.dex_unknown_description)
                // Undiscovered critters show as a flat dark silhouette.
                CreatureView(
                    Creatures.of(species),
                    Expression.Sleepy,
                    hidden,
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(Color(0xFFB9AEB3), blendMode = BlendMode.SrcIn)
                        },
                    animated = false,
                )
                Text(stringResource(R.string.dex_unknown), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun VisitCardSection(myCode: String?, invite: InviteResult?, onInvite: (String) -> Unit, onEdit: () -> Unit) {
    val context = LocalContext.current
    var friendCode by remember { mutableStateOf("") }
    val shareTitle = stringResource(R.string.visit_share)
    // An accepted invite empties the field; the confirmation stays until the next edit.
    LaunchedEffect(invite) { if (invite is InviteResult.Invited) friendCode = "" }
    KawaiiCard(Modifier.fillMaxWidth()) {
        Text("🏡  " + stringResource(R.string.visit_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.visit_hint), style = MaterialTheme.typography.bodyMedium)
        if (myCode == null) {
            Text(stringResource(R.string.visit_no_code), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(stringResource(R.string.visit_my_code), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelMedium)
            Text(myCode, style = MaterialTheme.typography.titleMedium)
            OutlinedButton(
                {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, myCode)
                    context.startActivity(Intent.createChooser(send, shareTitle))
                },
                Modifier.heightIn(min = 48.dp),
            ) { Text(shareTitle) }
        }
        OutlinedTextField(
            value = friendCode,
            onValueChange = { friendCode = it; onEdit() },
            label = { Text(stringResource(R.string.visit_friend_code)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        BigButton(stringResource(R.string.visit_invite), Modifier.fillMaxWidth().padding(top = 8.dp), enabled = friendCode.isNotBlank()) {
            onInvite(friendCode)
        }
        when (invite) {
            is InviteResult.Invited -> Text(
                stringResource(
                    if (invite.newInDex) R.string.visit_new else R.string.visit_again,
                    invite.card.species.displayName(),
                ),
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            InviteResult.Invalid -> Text(stringResource(R.string.visit_invalid), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium)
            null -> Unit
        }
    }
}
