package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AppBarRow
import androidx.compose.material3.AppBarRowScope
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.compose.settings.ui.expressive.SettingsMenuLink
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common__more_options
import gamerlogue.sharedui.generated.resources.settings__first_sync_library_message
import gamerlogue.sharedui.generated.resources.settings__first_sync_message
import gamerlogue.sharedui.generated.resources.settings__first_sync_title
import gamerlogue.sharedui.generated.resources.settings__library_sync_continue
import gamerlogue.sharedui.generated.resources.settings__linked_services
import gamerlogue.sharedui.generated.resources.settings__linked_services_hint
import gamerlogue.sharedui.generated.resources.settings__service_category_console
import gamerlogue.sharedui.generated.resources.settings__service_category_pc
import gamerlogue.sharedui.generated.resources.settings__service_category_reviews
import gamerlogue.sharedui.generated.resources.settings__service_category_tracker
import gamerlogue.sharedui.generated.resources.settings__service_connect
import gamerlogue.sharedui.generated.resources.settings__service_disconnect
import gamerlogue.sharedui.generated.resources.settings__service_disconnect_message
import gamerlogue.sharedui.generated.resources.settings__service_disconnect_title
import gamerlogue.sharedui.generated.resources.settings__service_open_profile
import gamerlogue.sharedui.generated.resources.settings__service_pc_only
import gamerlogue.sharedui.generated.resources.settings__service_refresh_profile
import gamerlogue.sharedui.generated.resources.settings__service_resync_ids
import gamerlogue.sharedui.generated.resources.settings__service_web_unsupported
import gamerlogue.sharedui.generated.resources.settings__sync
import gamerlogue.sharedui.generated.resources.settings__sync_summary
import gamerlogue.sharedui.generated.resources.sync__matches
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.EditNoteW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.FormatListBulletedW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.JoystickW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.KeyboardArrowRightW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LinkOffW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LinkW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.MoreVertW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.OpenInNewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RefreshW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StyleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SyncW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TimerW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ToysAndGamesW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TrophyW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.EpicgamesSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.GogdotcomSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.MetacriticSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.OpencriticSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.PlaystationSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.SteamSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.UbisoftSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.svgl.icons.XboxSvgl
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.expressiveSegmentedShapes
import it.maicol07.gamerlogue.extensions.openURL
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.ServiceCategory
import it.maicol07.gamerlogue.services.isServiceSyncSupported
import it.maicol07.gamerlogue.ui.components.ConfirmDialog
import it.maicol07.gamerlogue.ui.components.GroupedMenu
import it.maicol07.gamerlogue.ui.components.HintCard
import it.maicol07.gamerlogue.ui.components.OverflowMenuState
import it.maicol07.gamerlogue.ui.components.SectionIcon
import it.maicol07.gamerlogue.ui.components.TooltipBox
import it.maicol07.gamerlogue.ui.components.labelRes
import it.maicol07.gamerlogue.ui.components.layout.ExpandArrow
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.layout.readableWidth
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.settings.components.SettingsGroupHeader
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons as MaterialSymbols
import io.github.kingsword09.symbolcraft.symbols.icons.svgl.Icons as SvglIcons

// ponytail: fixed room for the service name; measure the title if long names still crowd the actions.
private val MinHeadlineWidth = 128.dp
private val ActionGap = 2.dp

@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun LinkedServicesView() {
    val navigationState = LocalNavigationState.current
    ScreenScaffold(title = Res.string.settings__linked_services) {
        if (isServiceSyncSupported) {
            LinkedServicesContent(
                viewModel = koinViewModel(),
                navigateToSync = { service, action ->
                    navigationState.backStack.add(RootNavTree.ServiceSync(service, action))
                },
                navigateToSyncSettings = { navigationState.backStack.add(RootNavTree.SyncSettings) },
                navigateToMatches = { navigationState.backStack.add(RootNavTree.SyncMatches(it)) },
            )
        } else {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(Res.string.settings__service_web_unsupported),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LinkedServicesContent(
    viewModel: LinkedServicesViewModel,
    navigateToSync: (ExternalService, ServiceSyncAction) -> Unit,
    navigateToSyncSettings: () -> Unit,
    navigateToMatches: (ExternalService) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val aiEnabled by viewModel.aiEnabled.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    // A sync flow runs on its own screen (its own ViewModel instance) and persists to settings; re-read
    // when we return so the list reflects any connect/disconnect/sync that happened while away.
    LifecycleResumeEffect(Unit) {
        viewModel.refreshAll()
        onPauseOrDispose {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
            .readableWidth()
            .navigationBarsPadding()
            .padding(bottom = Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        HintCard(stringResource(Res.string.settings__linked_services_hint))
        SettingsMenuLink(
            title = { Text(stringResource(Res.string.settings__sync)) },
            subtitle = { Text(stringResource(Res.string.settings__sync_summary)) },
            icon = {
                SectionIcon(
                    MaterialSymbols.SyncW500Rounded,
                    MaterialShapes.Cookie6Sided,
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                )
            },
            action = { Icon(MaterialSymbols.KeyboardArrowRightW500Rounded, null) },
            onClick = navigateToSyncSettings,
            shapes = ListItemDefaults.expressiveSegmentedShapes(0, 1),
            colors = ListItemDefaults.expressiveSegmentedColors(),
        )

        val stateOf = { service: ExternalService -> uiState.services[service] ?: LinkedServicesViewModel.ServiceState() }
        val uriHandler = LocalUriHandler.current
        // A service with no sign-in asks for the user's public handle before its connect flow.
        var askHandleFor by remember { mutableStateOf<ExternalService?>(null) }
        var confirmDisconnect by remember { mutableStateOf<ExternalService?>(null) }
        confirmDisconnect?.let { service ->
            ConfirmDialog(
                icon = MaterialSymbols.LinkOffW500Rounded,
                title = Res.string.settings__service_disconnect_title,
                message = Res.string.settings__service_disconnect_message,
                confirmLabel = Res.string.settings__service_disconnect,
                destructive = true,
                onConfirm = { viewModel.disconnect(service) },
                onDismiss = { confirmDisconnect = null },
            )
        }
        // Turning a sync on opens its reviewed run: say why first. Cancelling leaves the sync off.
        var activating by remember { mutableStateOf<Pair<ExternalService, ServiceSyncAction>?>(null) }
        activating?.let { (service, action) ->
            ConfirmDialog(
                icon = MaterialSymbols.SyncW500Rounded,
                title = Res.string.settings__first_sync_title,
                message = if (action == ServiceSyncAction.PREVIEW_LIBRARY_SYNC) {
                    Res.string.settings__first_sync_library_message
                } else {
                    Res.string.settings__first_sync_message
                },
                confirmLabel = Res.string.settings__library_sync_continue,
                destructive = false,
                onConfirm = {
                    when (action) {
                        ServiceSyncAction.PREVIEW_WISHLIST -> viewModel.toggleWishlistSync(service, true)
                        ServiceSyncAction.PREVIEW_LIBRARY_SYNC -> viewModel.toggleLibrarySync(service, true)
                        ServiceSyncAction.SYNC_REVIEWS -> viewModel.toggleReviewSync(service, true)
                        else -> error("$action is not turned on by a toggle")
                    }
                    navigateToSync(service, action)
                },
                onDismiss = { activating = null },
            )
        }
        askHandleFor?.let { service ->
            HandleDialog(
                onConfirm = { handle ->
                    askHandleFor = null
                    viewModel.setHandle(service, handle)
                    navigateToSync(service, ServiceSyncAction.CONNECT)
                },
                onDismiss = { askHandleFor = null },
            )
        }
        val serviceItem: @Composable (ExternalService, ListItemShapes, Boolean?, () -> Unit) -> Unit =
            { service, shapes, expanded, onToggleExpand ->
                val state = stateOf(service)
                ServiceItem(
                    service = service,
                    state = state,
                    shapes = shapes,
                    expanded = expanded,
                    onToggleExpand = onToggleExpand,
                    onOpenProfile = state.profile?.profileUrl?.let { url -> { uriHandler.openURL(url) } },
                    onRefreshProfile = { navigateToSync(service, ServiceSyncAction.REFRESH_PROFILE) },
                    onConnect = {
                        if (viewModel.connector(service).needsHandle) {
                            askHandleFor = service
                        } else {
                            navigateToSync(service, ServiceSyncAction.CONNECT)
                        }
                    },
                    onDisconnect = { confirmDisconnect = service },
                    onOpenMatches = { navigateToMatches(service) },
                    onResyncIds = if (state.connected && service == ExternalService.BACKLOGGERY) {
                        { navigateToSync(service, ServiceSyncAction.RESYNC_IDS) }
                    } else {
                        null
                    },
                )
            }
        val serviceActions: @Composable (ExternalService) -> Unit = { service ->
            val state = stateOf(service)
            ServiceActions(
                wishlistSync = state.wishlistSync.takeIf { viewModel.connector(service).wishlist != null },
                onToggleWishlist = { enabled ->
                    if (enabled) {
                        activating = service to ServiceSyncAction.PREVIEW_WISHLIST
                    } else {
                        viewModel.toggleWishlistSync(service, false)
                    }
                },
                onWishlistSyncNow = { navigateToSync(service, ServiceSyncAction.PREVIEW_WISHLIST) },
                librarySync = state.librarySync.takeIf { viewModel.connector(service).syncsLibrary },
                writesLibrary = viewModel.connector(service).statusWrite != null,
                onToggleLibrarySync = { enabled ->
                    // The first sync is always reviewed: nothing is written unattended before it. Later ones are left
                    // to the background sync.
                    scope.launch {
                        if (enabled && !viewModel.hasSyncedLibrary(service)) {
                            activating = service to ServiceSyncAction.PREVIEW_LIBRARY_SYNC
                        } else {
                            viewModel.toggleLibrarySync(service, enabled)
                        }
                    }
                },
                onLibrarySyncNow = { navigateToSync(service, ServiceSyncAction.PREVIEW_LIBRARY_SYNC) },
                reviewSync = state.reviewSync.takeIf { viewModel.connector(service).readsReviews },
                writesReviews = viewModel.connector(service).writesReviews,
                onToggleReviewSync = { enabled ->
                    // Like the library: the first sync is the reviewed one; this run shows its plan.
                    if (enabled) {
                        activating = service to ServiceSyncAction.SYNC_REVIEWS
                    } else {
                        viewModel.toggleReviewSync(service, false)
                    }
                },
                onReviewSyncNow = { navigateToSync(service, ServiceSyncAction.SYNC_REVIEWS) },
                // A service with only thumbs takes the rating that makes one a thumbs up.
                thumbsUpFrom = state.thumbsUpFrom.takeIf { viewModel.connector(service).reviewRatingStep == null },
                onThumbsUpFrom = { viewModel.setThumbsUpFrom(service, it) },
                reviewLanguage = ReviewLanguage(state.reviewLanguage) { viewModel.setReviewLanguage(service, it) }
                    // One already set can still be cleared with AI off.
                    .takeIf { viewModel.connector(service).writesReviews && (aiEnabled || state.reviewLanguage != null) },
                // A review-only service has no library to import: its reviews come with the review sync.
                onImport = { navigateToSync(service, ServiceSyncAction.IMPORT_LIBRARY) }
                    .takeUnless { service.category == ServiceCategory.REVIEWS },
                platformChoices = viewModel.connector(service).platformChoices,
                importPlatform = state.importPlatform,
                onImportPlatform = { viewModel.setImportPlatform(service, it) },
            )
        }
        ExternalService.entries.groupBy { it.category }.forEach { (category, services) ->
            Column {
                SettingsGroupHeader(stringResource(category.labelRes()))
                CollapsibleServices(
                    services = services,
                    connected = { stateOf(it).connected },
                    item = serviceItem,
                    actions = serviceActions,
                )
            }
        }
    }
}

/**
 * Top-level row: service logo + name + connect/disconnect, with the linked account below when connected.
 * Once connected the row toggles the service's actions, with an arrow showing the [expanded] state (null: not connected);
 * the saved matches, refreshing the profile and, when [onOpenProfile] is non-null, opening the account's public page always sit in
 * the overflow menu.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun ServiceItem(
    service: ExternalService,
    state: LinkedServicesViewModel.ServiceState,
    shapes: ListItemShapes,
    expanded: Boolean?,
    onToggleExpand: () -> Unit,
    onOpenProfile: (() -> Unit)?,
    onRefreshProfile: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenMatches: () -> Unit,
    onResyncIds: (() -> Unit)?,
) {
    val connected = state.connected

    SegmentedListItem(
        onClick = if (connected) onToggleExpand else onConnect,
        shapes = shapes,
        colors = ListItemDefaults.expressiveSegmentedColors(),
        leadingContent = {
            // Platform logo stays visible regardless of the linked account; the container turns
            // primary once the service is connected.
            SectionIcon(
                service.icon(),
                MaterialShapes.Cookie4Sided,
                if (connected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                if (connected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                service.logoUrl(),
            )
        },
        trailingContent = {
            if (connected) {
                // The actions leave MinHeadlineWidth to the name: those that don't fit move to the overflow menu.
                Row(
                    Modifier.layout { measurable, constraints ->
                        val maxWidth = (constraints.maxWidth - MinHeadlineWidth.roundToPx()).coerceAtLeast(0)
                        val placeable = measurable.measure(constraints.copy(maxWidth = maxWidth))
                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val disconnect = stringResource(Res.string.settings__service_disconnect)
                    val resyncIds = stringResource(Res.string.settings__service_resync_ids)
                    val matches = stringResource(Res.string.sync__matches)
                    val moreOptions = stringResource(Res.string.common__more_options)
                    val refreshProfile = stringResource(Res.string.settings__service_refresh_profile)
                    val openProfile = stringResource(Res.string.settings__service_open_profile)
                    val buttons = listOfNotNull(
                        ServiceAction(MaterialSymbols.LinkOffW500Rounded, disconnect, onDisconnect),
                        onResyncIds?.let { ServiceAction(MaterialSymbols.SyncW500Rounded, resyncIds, it) },
                    )
                    val menuOnly = listOfNotNull(
                        ServiceAction(MaterialSymbols.LinkW500Rounded, matches, onOpenMatches),
                        ServiceAction(MaterialSymbols.RefreshW500Rounded, refreshProfile, onRefreshProfile),
                        onOpenProfile?.let { ServiceAction(MaterialSymbols.OpenInNewW500Rounded, openProfile, it) },
                    )
                    val overflow = remember { OverflowMenuState() }
                    AppBarRow(
                        modifier = Modifier.weight(1f, fill = false),
                        overflowIndicator = {
                            IconButton(
                                onClick = { overflow.isOpen = true },
                                modifier = with(overflow) { Modifier.overflowButton() }.padding(horizontal = ActionGap),
                                shapes = IconButtonDefaults.shapes(),
                            ) { Icon(MaterialSymbols.MoreVertW500Rounded, contentDescription = moreOptions) }
                            ServiceMenu(overflow, buttons, menuOnly)
                        },
                    ) {
                        for (action in buttons) serviceButton(action, overflow)
                        // Fills the whole width, so it never fits and the overflow button is always there.
                        customItem(appbarContent = { Spacer(Modifier.fillMaxWidth()) }, menuContent = {})
                    }
                    expanded?.let { ExpandArrow(it, Modifier.padding(start = ActionGap)) }
                }
            } else {
                val connect = stringResource(Res.string.settings__service_connect)
                TooltipBox({ PlainTooltip { Text(connect) } }) {
                    FilledTonalIconButton(onClick = onConnect, shapes = IconButtonDefaults.shapes()) {
                        Icon(MaterialSymbols.LinkW500Rounded, contentDescription = connect)
                    }
                }
            }
        },
        // Account row below the platform name when connected.
        supportingContent = if (connected) {
            { ServiceAccountRow(state.profile) }
        } else {
            null
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(service.labelRes()), style = MaterialTheme.typography.titleMediumEmphasized)
            service.platformNoteRes()?.let { note ->
                Text(
                    stringResource(note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private class ServiceAction(val icon: ImageVector, val label: String, val onClick: () -> Unit)

/** A connected service's action: an icon button while it fits, then an item of [ServiceMenu]. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
private fun AppBarRowScope.serviceButton(action: ServiceAction, overflow: OverflowMenuState) = customItem(
    appbarContent = {
        TooltipBox(
            { PlainTooltip { Text(action.label) } },
            with(overflow) { Modifier.overflowItem(action.label) }.padding(horizontal = ActionGap)
        ) {
            IconButton(onClick = action.onClick, shapes = IconButtonDefaults.shapes()) {
                Icon(action.icon, contentDescription = action.label)
            }
        }
    },
    menuContent = {},
)

/** The [buttons] the row has no room for, then the actions that are only here. */
@Composable
private fun ServiceMenu(overflow: OverflowMenuState, buttons: List<ServiceAction>, menuOnly: List<ServiceAction>) =
    GroupedMenu(expanded = overflow.isOpen, onDismissRequest = { overflow.isOpen = false }) {
        val actions = buttons.filter { overflow.isHidden(it.label) } + menuOnly
        actions.forEachIndexed { index, action ->
            DropdownMenuItem(
                text = { Text(action.label) },
                shape = MenuDefaults.itemShape(index, actions.size).shape,
                leadingIcon = { Icon(action.icon, contentDescription = null) },
                onClick = {
                    overflow.isOpen = false
                    action.onClick()
                },
            )
        }
    }

// One branch per service; a map would only lose the exhaustiveness check.
@Suppress("CyclomaticComplexMethod")
internal fun ExternalService.icon(): ImageVector = when (this) {
    ExternalService.STEAM -> Icons.SteamSimpleIcons
    ExternalService.PLAYSTATION -> Icons.PlaystationSimpleIcons
    ExternalService.XBOX -> SvglIcons.XboxSvgl
    ExternalService.GOG -> Icons.GogdotcomSimpleIcons
    ExternalService.EPIC -> Icons.EpicgamesSimpleIcons
    // Nintendo's logo was pulled from simple-icons/svgl on legal request; use a neutral gaming glyph.
    ExternalService.NINTENDO -> MaterialSymbols.JoystickW500Rounded
    ExternalService.UBISOFT -> Icons.UbisoftSimpleIcons
    // No tracker has a brand icon on simple-icons/svgl; each gets a distinct neutral glyph instead.
    ExternalService.BACKLOGGERY -> MaterialSymbols.FormatListBulletedW500Rounded
    ExternalService.BACKLOGGD -> MaterialSymbols.StyleW500Rounded
    ExternalService.HOWLONGTOBEAT -> MaterialSymbols.TimerW500Rounded
    ExternalService.GROUVEE -> MaterialSymbols.TrophyW500Rounded
    ExternalService.INFINITE_BACKLOG -> MaterialSymbols.EditNoteW500Rounded
    ExternalService.STASH -> MaterialSymbols.ToysAndGamesW500Rounded
    ExternalService.METACRITIC -> Icons.MetacriticSimpleIcons
    ExternalService.OPENCRITIC -> Icons.OpencriticSimpleIcons
}

// No tracker has a brand icon on simple-icons/svgl, and bundling their artwork would redistribute it: their
// own icon is loaded at runtime instead, with the glyph above as the fallback. Grouvee's comes from its CDN
// (content-hashed: a redeploy breaks the URL and falls back to the glyph); Stash's site has none, so it uses
// the Play Store icon of its app (io.stashteam.games.tracker.stashapp). HowLongToBeat uses Google's cached
// favicon because its own image endpoint returns 403 to non-browser requests.
internal fun ExternalService.logoUrl(): String? = when (this) {
    ExternalService.BACKLOGGD -> "https://backloggd.com/apple-touch-icon.png"
    ExternalService.BACKLOGGERY -> "https://backloggery.com/img/icons/favicon-32x32.png"
    ExternalService.HOWLONGTOBEAT -> "https://www.google.com/s2/favicons?domain=howlongtobeat.com&sz=64"
    ExternalService.INFINITE_BACKLOG -> "https://images.infinitebacklog.net/images/icons/apple-touch-icon-152x152.png"
    // Pulled from simple-icons/svgl on Nintendo's request, so it is loaded from nintendo.com, never bundled.
    ExternalService.NINTENDO -> "https://www.nintendo.com/eu/app/media/images/01_website_elements/icons/Nintendo_Website_icon_114x114.png"
    ExternalService.GROUVEE -> "https://files-grouvee-com.b-cdn.net/img/apple-touch-icon.ef9bfb53f6a7.png"
    ExternalService.STASH ->
        "https://play-lh.googleusercontent.com/_tk5SamI5kPyLodXp0hLMSMBK3AFeoImF0ZtIzdsS-xYVRHWnTnOw9wCk9sedN3QXi9jL898L3bU62d61P2_gg=s96"

    else -> null
}

private fun ServiceCategory.labelRes(): StringResource = when (this) {
    ServiceCategory.CONSOLE -> Res.string.settings__service_category_console
    ServiceCategory.PC -> Res.string.settings__service_category_pc
    ServiceCategory.TRACKER -> Res.string.settings__service_category_tracker
    ServiceCategory.REVIEWS -> Res.string.settings__service_category_reviews
}

// Ubisoft's console releases are already covered by their own platform connectors, so this
// connector only ever reflects the PC (Ubisoft Connect launcher) copy of a game.
private fun ExternalService.platformNoteRes(): StringResource? = when (this) {
    ExternalService.UBISOFT -> Res.string.settings__service_pc_only
    else -> null
}
