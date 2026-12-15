package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.game__subscriptions_title
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StorefrontW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.EaSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.PlaystationSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.UbisoftSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.svgl.icons.XboxSvgl
import it.maicol07.gamerlogue.data.GameSubscription
import org.jetbrains.compose.resources.stringResource
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.Icons as SimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.svgl.Icons as SvglIcons

/** Display name of each tier the app knows, keyed by the server's service and tier ids. */
private val SubscriptionTiers: Map<String, Map<String, String>> = mapOf(
    "xbox_game_pass" to mapOf(
        "essential" to "Game Pass Essential",
        "premium" to "Game Pass Premium",
        "ultimate" to "Game Pass Ultimate",
        "pc" to "PC Game Pass",
    ),
    "playstation_plus" to mapOf(
        "extra" to "PlayStation Plus Extra",
        "premium" to "PlayStation Plus Premium",
    ),
    "ubisoft_plus" to mapOf(
        "classics" to "Ubisoft+ Classics",
        "premium" to "Ubisoft+ Premium",
    ),
    "ea_play" to mapOf(
        "play" to "EA Play",
        "pro" to "EA Play Pro",
    ),
)

private fun subscriptionIcon(service: String): ImageVector? = when (service) {
    "xbox_game_pass" -> SvglIcons.XboxSvgl
    "playstation_plus" -> SimpleIcons.PlaystationSimpleIcons
    "ubisoft_plus" -> SimpleIcons.UbisoftSimpleIcons
    "ea_play" -> SimpleIcons.EaSimpleIcons
    else -> null
}

/** One chip per tier whose catalog includes the game; services and tiers the app doesn't know are skipped. */
@Composable
internal fun GameSubscriptions(subscriptions: List<GameSubscription>) {
    val chips = remember(subscriptions) {
        subscriptions.flatMap { sub ->
            val names = SubscriptionTiers[sub.service].orEmpty()
            sub.tiers.mapNotNull { tier -> names[tier]?.let { it to subscriptionIcon(sub.service) } }
        }
    }
    if (chips.isEmpty()) return

    ChipSection(stringResource(Res.string.game__subscriptions_title), Icons.StorefrontW500Rounded) {
        for ((name, icon) in chips) {
            InfoChip(name, icon)
        }
    }
}
