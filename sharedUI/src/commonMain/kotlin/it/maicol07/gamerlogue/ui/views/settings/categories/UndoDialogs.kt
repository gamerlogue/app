package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_cancel
import gamerlogue.sharedui.generated.resources.common_ok
import gamerlogue.sharedui.generated.resources.sync__undo_confirm
import gamerlogue.sharedui.generated.resources.sync__undo_game_title
import gamerlogue.sharedui.generated.resources.sync__undo_not_sent
import gamerlogue.sharedui.generated.resources.sync__undo_report_changed
import gamerlogue.sharedui.generated.resources.sync__undo_report_failed
import gamerlogue.sharedui.generated.resources.sync__undo_report_title
import gamerlogue.sharedui.generated.resources.sync__undo_run_title
import gamerlogue.sharedui.generated.resources.sync__undo_text
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ErrorW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.UndoW500Rounded
import it.maicol07.gamerlogue.services.SyncGame
import it.maicol07.gamerlogue.services.SyncRun
import it.maicol07.gamerlogue.services.UndoReport
import it.maicol07.gamerlogue.ui.components.labelRes
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import org.jetbrains.compose.resources.stringResource

/**
 * The dialogs of undoing a run, or one game of it: confirming the one [asking] (a null game: the whole run), then
 * telling what was left as it is. [onAnswer] closes the first.
 */
@Composable
internal fun UndoDialogs(viewModel: SyncHistoryViewModel, asking: Pair<SyncRun, SyncGame?>?, onAnswer: () -> Unit) {
    asking?.let { (run, game) ->
        UndoDialog(
            run,
            game,
            onConfirm = {
                onAnswer()
                viewModel.undo(run, game)
            },
            onDismiss = onAnswer,
        )
    }
    val report by viewModel.undoReport.collectAsStateWithLifecycle()
    report?.let { (run, result) -> UndoReportDialog(run, result, onDismiss = viewModel::dismissUndoReport) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UndoDialog(run: SyncRun, game: SyncGame?, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val service = stringResource(run.service.labelRes())
    // Sent, but with no way back there: a first review, a play time, a service that can't remove games.
    val undoable = run.undo.sent.mapTo(mutableSetOf()) { it.gameId }
    val stuck = run.sent.count { (game == null || it.gameId == game.gameId) && it.gameId !in undoable && it.gameId !in run.undone }
    AppAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.UndoW500Rounded, contentDescription = null) },
        title = {
            Text(
                if (game == null) {
                    stringResource(Res.string.sync__undo_run_title)
                } else {
                    stringResource(Res.string.sync__undo_game_title, game.name)
                },
            )
        },
        text = {
            val text = stringResource(Res.string.sync__undo_text, service)
            Text(if (stuck == 0) text else "$text\n\n${stringResource(Res.string.sync__undo_not_sent, service, stuck)}")
        },
        confirmButton = {
            TextButton(onClick = onConfirm, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.sync__undo_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.common_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UndoReportDialog(run: SyncRun, report: UndoReport, onDismiss: () -> Unit) = AppAlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.ErrorW500Rounded, contentDescription = null) },
    title = { Text(stringResource(Res.string.sync__undo_report_title)) },
    text = {
        val service = stringResource(run.service.labelRes())
        val changed = stringResource(Res.string.sync__undo_report_changed, report.changed).takeIf { report.changed > 0 }
        val failed = stringResource(Res.string.sync__undo_report_failed, report.failed, service).takeIf { report.failed > 0 }
        Text(listOfNotNull(changed, failed).joinToString("\n\n"))
    },
    confirmButton = {
        TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(Res.string.common_ok)) }
    },
)
