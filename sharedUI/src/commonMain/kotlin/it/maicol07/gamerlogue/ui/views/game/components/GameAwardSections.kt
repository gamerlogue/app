package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import at.released.igdbclient.model.AwardEntry
import at.released.igdbclient.model.Game
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.game__awards_nominated
import gamerlogue.sharedui.generated.resources.game__awards_title
import gamerlogue.sharedui.generated.resources.game__awards_won
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TrophyW500Rounded
import it.maicol07.gamerlogue.ui.theme.Dimens
import org.jetbrains.compose.resources.stringResource

/** Award nominations of [game], one group per ceremony (newest first), wins apart from nominations. */
@Composable
internal fun GameAwards(game: Game) {
    val ceremonies = remember(game) {
        game.award_entries
            .groupBy { it.award_category?.award_ceremony?.event }
            .entries
            .sortedByDescending { it.key?.start_time?.getEpochSecond() ?: Long.MIN_VALUE }
    }
    if (ceremonies.isEmpty()) return

    GameSection(stringResource(Res.string.game__awards_title), Icons.TrophyW500Rounded) {
        for ((event, entries) in ceremonies) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                event?.name?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                val (wins, nominations) = entries.partition { it.winner }
                AwardRow(stringResource(Res.string.game__awards_won), wins, Icons.TrophyW500Rounded)
                AwardRow(stringResource(Res.string.game__awards_nominated), nominations, icon = null)
            }
        }
    }
}

@Composable
private fun AwardRow(label: String, entries: List<AwardEntry>, icon: ImageVector?) {
    if (entries.isEmpty()) return
    Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap), modifier = Modifier.fillMaxWidth()) {
        for (entry in entries) {
            entry.award_category?.name?.let { InfoChip(it, icon) }
        }
    }
}
