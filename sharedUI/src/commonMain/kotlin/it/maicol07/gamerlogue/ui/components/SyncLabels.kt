package it.maicol07.gamerlogue.ui.components

import androidx.compose.runtime.Composable
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__service_backloggd
import gamerlogue.sharedui.generated.resources.settings__service_backloggery
import gamerlogue.sharedui.generated.resources.settings__service_epic
import gamerlogue.sharedui.generated.resources.settings__service_gog
import gamerlogue.sharedui.generated.resources.settings__service_grouvee
import gamerlogue.sharedui.generated.resources.settings__service_howlongtobeat
import gamerlogue.sharedui.generated.resources.settings__service_infinite_backlog
import gamerlogue.sharedui.generated.resources.settings__service_metacritic
import gamerlogue.sharedui.generated.resources.settings__service_nintendo
import gamerlogue.sharedui.generated.resources.settings__service_opencritic
import gamerlogue.sharedui.generated.resources.settings__service_phase_reading
import gamerlogue.sharedui.generated.resources.settings__service_phase_writing
import gamerlogue.sharedui.generated.resources.settings__service_playstation
import gamerlogue.sharedui.generated.resources.settings__service_stash
import gamerlogue.sharedui.generated.resources.settings__service_steam
import gamerlogue.sharedui.generated.resources.settings__service_ubisoft
import gamerlogue.sharedui.generated.resources.settings__service_xbox
import gamerlogue.sharedui.generated.resources.sync__kind_library
import gamerlogue.sharedui.generated.resources.sync__kind_reviews
import gamerlogue.sharedui.generated.resources.sync__kind_wishlist
import gamerlogue.sharedui.generated.resources.sync__notification_progress
import gamerlogue.sharedui.generated.resources.sync__stage_signing_in
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.SyncKind
import it.maicol07.gamerlogue.services.SyncStage
import it.maicol07.gamerlogue.services.SyncStep
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// One branch per service; a map would only lose the exhaustiveness check.
@Suppress("CyclomaticComplexMethod")
internal fun ExternalService.labelRes(): StringResource = when (this) {
    ExternalService.STEAM -> Res.string.settings__service_steam
    ExternalService.PLAYSTATION -> Res.string.settings__service_playstation
    ExternalService.XBOX -> Res.string.settings__service_xbox
    ExternalService.GOG -> Res.string.settings__service_gog
    ExternalService.EPIC -> Res.string.settings__service_epic
    ExternalService.NINTENDO -> Res.string.settings__service_nintendo
    ExternalService.UBISOFT -> Res.string.settings__service_ubisoft
    ExternalService.BACKLOGGERY -> Res.string.settings__service_backloggery
    ExternalService.BACKLOGGD -> Res.string.settings__service_backloggd
    ExternalService.HOWLONGTOBEAT -> Res.string.settings__service_howlongtobeat
    ExternalService.GROUVEE -> Res.string.settings__service_grouvee
    ExternalService.INFINITE_BACKLOG -> Res.string.settings__service_infinite_backlog
    ExternalService.STASH -> Res.string.settings__service_stash
    ExternalService.METACRITIC -> Res.string.settings__service_metacritic
    ExternalService.OPENCRITIC -> Res.string.settings__service_opencritic
}

internal val SyncKind.label
    get() = when (this) {
        SyncKind.WISHLIST -> Res.string.sync__kind_wishlist
        SyncKind.LIBRARY -> Res.string.sync__kind_library
        SyncKind.REVIEWS -> Res.string.sync__kind_reviews
    }

internal val SyncStage.labelRes: StringResource
    get() = when (this) {
        SyncStage.SIGNING_IN -> Res.string.sync__stage_signing_in
        SyncStage.READING -> Res.string.settings__service_phase_reading
        SyncStage.WRITING -> Res.string.settings__service_phase_writing
    }

/** "Writing… 12 of 40"; just "Reading… 12" until the step knows its total. */
@Composable
internal fun SyncStep.text(): String {
    val label = stringResource(stage.labelRes)
    return when {
        total > 0 -> "$label ${stringResource(Res.string.sync__notification_progress, done, total)}"
        done > 0 -> "$label $done"
        else -> label
    }
}
