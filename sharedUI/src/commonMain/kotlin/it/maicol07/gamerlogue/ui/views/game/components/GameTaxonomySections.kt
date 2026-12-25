package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import at.released.igdbclient.model.Game
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.game__game_modes_title
import gamerlogue.sharedui.generated.resources.game__genres_title
import gamerlogue.sharedui.generated.resources.game__keywords_title
import gamerlogue.sharedui.generated.resources.game__multiplayer_campaign_coop
import gamerlogue.sharedui.generated.resources.game__multiplayer_drop_in
import gamerlogue.sharedui.generated.resources.game__multiplayer_lan_coop
import gamerlogue.sharedui.generated.resources.game__multiplayer_limit
import gamerlogue.sharedui.generated.resources.game__multiplayer_offline
import gamerlogue.sharedui.generated.resources.game__multiplayer_offline_coop
import gamerlogue.sharedui.generated.resources.game__multiplayer_online
import gamerlogue.sharedui.generated.resources.game__multiplayer_online_coop
import gamerlogue.sharedui.generated.resources.game__multiplayer_split_screen
import gamerlogue.sharedui.generated.resources.game__multiplayer_title
import gamerlogue.sharedui.generated.resources.game__player_perspectives_title
import gamerlogue.sharedui.generated.resources.game__themes_title
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CategoryW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.GroupW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.JoystickW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StyleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TagW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.VisibilityW500Rounded
import it.maicol07.gamerlogue.extensions.igdb.icon
import it.maicol07.gamerlogue.extensions.igdb.localizedName
import it.maicol07.gamerlogue.ui.views.list.GameListPreset
import it.maicol07.gamerlogue.ui.views.list.GameListPresetType
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Keywords are a long tail; only the most relevant ones are worth the vertical space. */
private const val MaxKeywords = 15

@Composable
internal fun GameGenresAndThemes(game: Game, onPresetClick: (GameListPreset) -> Unit) {
    if (game.genres.isNotEmpty()) {
        ChipSection(stringResource(Res.string.game__genres_title), Icons.CategoryW500Rounded) {
            for (genre in game.genres) {
                val name = genre.localizedName
                MetadataChip(name, genre.icon) {
                    onPresetClick(GameListPreset(GameListPresetType.GENRE, genre.id.toInt(), name))
                }
            }
        }
    }
    if (game.themes.isNotEmpty()) {
        ChipSection(stringResource(Res.string.game__themes_title), Icons.StyleW500Rounded) {
            for (theme in game.themes) {
                val name = theme.localizedName
                MetadataChip(name, theme.icon) {
                    onPresetClick(GameListPreset(GameListPresetType.THEME, theme.id.toInt(), name))
                }
            }
        }
    }
    if (game.game_modes.isNotEmpty()) {
        ChipSection(stringResource(Res.string.game__game_modes_title), Icons.JoystickW500Rounded) {
            for (mode in game.game_modes) {
                val name = mode.localizedName
                MetadataChip(name, mode.icon) {
                    onPresetClick(GameListPreset(GameListPresetType.GAME_MODE, mode.id.toInt(), name))
                }
            }
        }
    }
    if (game.player_perspectives.isNotEmpty()) {
        ChipSection(stringResource(Res.string.game__player_perspectives_title), Icons.VisibilityW500Rounded) {
            for (perspective in game.player_perspectives) {
                val name = perspective.localizedName
                MetadataChip(name, perspective.icon) {
                    onPresetClick(GameListPreset(GameListPresetType.PLAYER_PERSPECTIVE, perspective.id.toInt(), name))
                }
            }
        }
    }
}

/** A multiplayer feature of a game, with its player limit: 0, as on IGDB, when unknown. */
private data class MultiplayerDetail(val label: StringResource, val limit: Int)

@Composable
internal fun GameMultiplayerDetails(game: Game) {
    val details = remember(game) {
        buildList {
            for (mode in game.multiplayer_modes) {
                if (mode.onlinecoop) add(MultiplayerDetail(Res.string.game__multiplayer_online_coop, mode.onlinecoopmax))
                if (mode.offlinecoop) add(MultiplayerDetail(Res.string.game__multiplayer_offline_coop, mode.offlinecoopmax))
                if (mode.campaigncoop) add(MultiplayerDetail(Res.string.game__multiplayer_campaign_coop, 0))
                if (mode.splitscreen) add(MultiplayerDetail(Res.string.game__multiplayer_split_screen, 0))
                if (mode.lancoop) add(MultiplayerDetail(Res.string.game__multiplayer_lan_coop, 0))
                if (mode.dropin) add(MultiplayerDetail(Res.string.game__multiplayer_drop_in, 0))
                if (mode.onlinemax > 1) add(MultiplayerDetail(Res.string.game__multiplayer_online, mode.onlinemax))
                if (mode.offlinemax > 1) add(MultiplayerDetail(Res.string.game__multiplayer_offline, mode.offlinemax))
            }
        }.distinct()
    }
    if (details.isEmpty()) return

    ChipSection(stringResource(Res.string.game__multiplayer_title), Icons.GroupW500Rounded) {
        for ((label, limit) in details) {
            val name = stringResource(label)
            InfoChip(
                if (limit > 0) pluralStringResource(Res.plurals.game__multiplayer_limit, limit, name, limit) else name,
                icon = null,
            )
        }
    }
}

@Composable
internal fun GameKeywords(game: Game, onPresetClick: (GameListPreset) -> Unit) {
    if (game.keywords.isEmpty()) return

    val items = remember(game) {
        game.keywords.filter { it.name.isNotBlank() }.distinctBy { it.name }
    }
    if (items.isEmpty()) return

    ChipSection(stringResource(Res.string.game__keywords_title), Icons.TagW500Rounded) {
        for (keyword in items.take(MaxKeywords)) {
            MetadataChip("#${keyword.name}", icon = null) {
                onPresetClick(GameListPreset(GameListPresetType.KEYWORD, keyword.id.toInt(), keyword.name))
            }
        }
    }
}
