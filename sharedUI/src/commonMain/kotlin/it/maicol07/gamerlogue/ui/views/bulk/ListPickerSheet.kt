// The file is named after the sheet, which is its entry point; the view model lives beside it.
@file:Suppress("MatchingDeclarationName")

package it.maicol07.gamerlogue.ui.views.bulk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.github.michaelbull.result.get
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.lists__new
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.AddW500Rounded
import it.maicol07.gamerlogue.core.StateViewModel
import it.maicol07.gamerlogue.data.UserList
import it.maicol07.gamerlogue.extensions.allPages
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.expressiveSegmentedShapes
import it.maicol07.gamerlogue.ui.components.layout.AdaptiveModalSheet
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.userlist.UserListForm
import it.maicol07.gamerlogue.ui.views.userlist.UserListFormDialog
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinViewModel

/** The signed-in user's lists, to pick one from. */
@KoinViewModel
class ListPickerViewModel : StateViewModel<ListPickerViewModel.UiState>(UiState()) {
    data class UiState(val lists: List<UserList> = emptyList(), val loading: Boolean = true)

    fun load() = viewModelScope.launch {
        val lists = safeRequest { UserList.scope().allPages() }.get().orEmpty()
        update { copy(lists = lists, loading = false) }
    }

    fun create(form: UserListForm, onCreate: (UserList) -> Unit) = viewModelScope.launch {
        val list = UserList().apply { form.applyTo(this) }
        if (safeRequest { list.save() }.isOk) onCreate(list)
    }
}

/** Picks the list the selected games go to, or a new one; [excludedListId] is the list they come from. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ListPickerSheet(
    title: StringResource,
    excludedListId: String?,
    onPick: (UserList) -> Unit,
    onDismiss: () -> Unit,
) {
    val viewModel = koinViewModel<ListPickerViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var formOpen by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.load() }
    val lists = uiState.lists.filter { it.id != excludedListId }
    AdaptiveModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.ItemGap),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleLargeEmphasized,
                modifier = Modifier.padding(bottom = Dimens.SectionGap)
            )
            if (uiState.loading) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { LoadingIndicator() }
            }
            lists.forEachIndexed { index, list ->
                SegmentedListItem(
                    onClick = { onPick(list) },
                    shapes = ListItemDefaults.expressiveSegmentedShapes(index, lists.size),
                    colors = ListItemDefaults.expressiveSegmentedColors(),
                ) { Text(list.name) }
            }
            FilledTonalButton(
                onClick = { formOpen = true },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().padding(top = Dimens.SectionGap)
            ) {
                Icon(Icons.AddW500Rounded, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Text(stringResource(Res.string.lists__new), modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
            }
        }
    }
    if (formOpen) {
        UserListFormDialog(
            initial = null,
            onSave = { viewModel.create(it, onPick) },
            onDelete = null,
            onDismiss = { formOpen = false }
        )
    }
}
