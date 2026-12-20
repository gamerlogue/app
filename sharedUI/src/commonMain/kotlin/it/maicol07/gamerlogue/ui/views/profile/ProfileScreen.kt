package it.maicol07.gamerlogue.ui.views.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.nav__profile
import gamerlogue.sharedui.generated.resources.profile__private
import gamerlogue.sharedui.generated.resources.profile__private_hint
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LockW500Rounded
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.core.appLink
import it.maicol07.gamerlogue.data.InteractionTarget
import it.maicol07.gamerlogue.data.User
import it.maicol07.gamerlogue.extensions.navigationBarsSpacer
import it.maicol07.gamerlogue.ui.components.imageviewer.isShareSupported
import it.maicol07.gamerlogue.ui.components.imageviewer.rememberShareUrl
import it.maicol07.gamerlogue.ui.components.layout.AppTopBar
import it.maicol07.gamerlogue.ui.components.layout.BrowseMaxWidth
import it.maicol07.gamerlogue.ui.components.layout.ReadableWidthLayout
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.social.ReportDialog
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.views.auth.LoginView
import it.maicol07.gamerlogue.ui.views.list.GamePick
import it.maicol07.gamerlogue.ui.views.list.GamePickEffect
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** The signed-in user's own profile, the top-level destination; the login screen when signed out. */
@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun ProfileView() {
    val navigationState = LocalNavigationState.current
    val authProvider = koinInject<AuthTokenProvider>()
    val session by authProvider.session.collectAsStateWithLifecycle()
    val userId = session.userId
    if (userId == null) {
        ScreenScaffold(
            title = Res.string.nav__profile,
            actions = { SettingsAction { navigationState.backStack.add(RootNavTree.Settings) } }
        ) {
            LoginView()
        }
    } else {
        UserProfileScreen(userId)
    }
}

/** Any user's profile, opened from a feed, a comment, a follower list… */
@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
@NonRestartableComposable
fun UserProfileView(userId: String) = UserProfileScreen(userId)

@Composable
private fun UserProfileScreen(userId: String) {
    val viewModels = rememberProfileViewModels(userId)
    val uiState by viewModels.profile.uiState.collectAsStateWithLifecycle()
    val navigationState = LocalNavigationState.current
    val editViewModel = koinViewModel<EditProfileViewModel>()
    var reportOpen by remember { mutableStateOf(false) }
    // Saveable: picking the banner leaves for the game list and comes back to the open editor.
    var editOpen by rememberSaveable { mutableStateOf(false) }

    // Every time the profile shows again (back from a review, a list…), so what changed meanwhile appears.
    LifecycleResumeEffect(Unit) {
        viewModels.reload()
        onPauseOrDispose {}
    }
    // Only the own profile asks for a banner: another profile on screen must not take its pick.
    if (uiState.isSelf) {
        GamePickEffect(BannerPickRequest) { ids ->
            ids.firstOrNull()?.let(editViewModel::pickBannerGame)
            editOpen = true
        }
    }

    ScreenScaffold(
        topBar = {
            ProfileTopBar(uiState, viewModels.profile, onEdit = { editOpen = true }, onReport = { reportOpen = true })
        }
    ) {
        ProfileContent(userId, uiState, viewModels)
    }

    if (reportOpen) ReportDialog(InteractionTarget.USER, userId, onDismiss = { reportOpen = false })
    if (editOpen) {
        EditProfileSheet(
            editViewModel,
            onDismiss = { editOpen = false },
            onSave = viewModels::reload,
            onPickBanner = {
                editOpen = false
                val pick = GamePick(BannerPickRequest, multiple = false)
                navigationState.backStack.add(RootNavTree.GameList(null, null, null, null, null, null, pick))
            },
        )
    }
}

/** The [GamePick] request under which the game list hands back the banner's game. */
private const val BannerPickRequest = "profile-banner"

@Composable
private fun ProfileTopBar(
    uiState: ProfileViewModel.UiState,
    viewModel: ProfileViewModel,
    onEdit: () -> Unit,
    onReport: () -> Unit,
) = AppTopBar(
    title = if (uiState.isSelf) stringResource(Res.string.nav__profile) else uiState.user?.displayName,
    actions = {
        val share = rememberShareUrl()
        // The profile's address, opened in the app where installed.
        val shareProfile = uiState.user?.id?.takeIf { isShareSupported }?.let { id ->
            { appLink(RootNavTree.UserProfile(id))?.let(share) ?: Unit }
        }
        if (uiState.isSelf) {
            SelfActions(onEdit, shareProfile)
        } else if (uiState.user != null || uiState.blocked) {
            OtherUserMenu(
                onShare = shareProfile,
                blocked = uiState.blocked,
                blockedByMe = uiState.blockedByMe,
                onBlock = viewModel::block,
                onUnblock = viewModel::unblock,
                onReport = onReport,
            )
        }
    }
)

private val PROFILE_TWO_COLUMN_WIDTH = 1000.dp
private val PROFILE_SIDEBAR_WIDTH = 360.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProfileContent(
    userId: String,
    uiState: ProfileViewModel.UiState,
    viewModels: ProfileViewModels,
) {
    val navigationState = LocalNavigationState.current
    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = uiState.refreshing,
        onRefresh = viewModels::refresh,
        state = pullState,
        modifier = Modifier.fillMaxSize(),
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullState,
                isRefreshing = uiState.refreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
        ReadableWidthLayout(Modifier.fillMaxSize(), max = BrowseMaxWidth) { browseSide ->
            val user = uiState.user
            if (maxWidth >= PROFILE_TWO_COLUMN_WIDTH && user != null) {
                TwoColumnProfileContent(
                    userId = userId,
                    user = user,
                    uiState = uiState,
                    viewModels = viewModels,
                    onNavigate = navigationState.backStack::add,
                    modifier = Modifier.fillMaxSize().padding(horizontal = browseSide),
                )
            } else {
                SingleColumnProfileContent(userId, uiState, viewModels, navigationState.backStack::add)
            }
        }
    }
}

@Composable
private fun TwoColumnProfileContent(
    userId: String,
    user: User,
    uiState: ProfileViewModel.UiState,
    viewModels: ProfileViewModels,
    onNavigate: (NavKey) -> Unit,
    modifier: Modifier,
) = Row(modifier) {
    Column(
        Modifier
            .width(PROFILE_SIDEBAR_WIDTH)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
    ) {
        ProfileHeader(
            user = user,
            state = uiState,
            onToggleFollow = viewModels.profile::toggleFollow,
            onConnections = { kind -> onNavigate(RootNavTree.UserConnections(userId, kind)) },
        )
        Spacer(Modifier.navigationBarsPadding())
    }
    VerticalDivider()
    Box(Modifier.weight(1f).fillMaxHeight()) {
        ProfileStatusOrPager(userId, uiState, viewModels, onNavigate)
    }
}

@Composable
private fun ProfileStatusOrPager(
    userId: String,
    uiState: ProfileViewModel.UiState,
    viewModels: ProfileViewModels,
    onNavigate: (NavKey) -> Unit,
) {
    when {
        uiState.loading -> ProfileLoading()
        uiState.blocked -> ProfileBlocked(canUnblock = uiState.blockedByMe, onUnblock = viewModels.profile::unblock)
        uiState.failed -> ProfileLoadError(onRetry = viewModels.profile::load)
        uiState.contentHidden -> ProfileMessage(Icons.LockW500Rounded, Res.string.profile__private, Res.string.profile__private_hint)
        else -> ProfilePager(userId, uiState, viewModels, onNavigate, Modifier.fillMaxSize())
    }
}

@Composable
private fun SingleColumnProfileContent(
    userId: String,
    uiState: ProfileViewModel.UiState,
    viewModels: ProfileViewModels,
    onNavigate: (NavKey) -> Unit,
) {
    val listState = rememberLazyListState()
    // Scrolling the content up first scrolls the header away, and only then the tab's own list.
    val headerFirst = remember(listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource) =
                if (available.y < 0) Offset(0f, -listState.dispatchRawDelta(-available.y)) else Offset.Zero
        }
    }
    ReadableWidthLayout { side ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().nestedScroll(headerFirst),
            contentPadding = PaddingValues(horizontal = side),
        ) {
            uiState.user?.let { user ->
                headerItem(userId, user, uiState, viewModels.profile, onNavigate)
            }
            profileBody(userId, uiState, viewModels, onNavigate)
            navigationBarsSpacer()
        }
    }
}

private fun LazyListScope.headerItem(
    userId: String,
    user: User,
    uiState: ProfileViewModel.UiState,
    viewModel: ProfileViewModel,
    onNavigate: (NavKey) -> Unit,
) = item(key = "header") {
    ProfileHeader(
        user = user,
        state = uiState,
        onToggleFollow = viewModel::toggleFollow,
        onConnections = { kind -> onNavigate(RootNavTree.UserConnections(userId, kind)) },
    )
}

/** Everything under the header: a status message, or the tabs and their pages. */
private fun LazyListScope.profileBody(
    userId: String,
    uiState: ProfileViewModel.UiState,
    viewModels: ProfileViewModels,
    onNavigate: (NavKey) -> Unit,
) {
    when {
        uiState.loading -> item { ProfileLoading() }
        uiState.blocked -> item {
            ProfileBlocked(canUnblock = uiState.blockedByMe, onUnblock = viewModels.profile::unblock)
        }
        uiState.failed -> item { ProfileLoadError(onRetry = viewModels.profile::load) }
        uiState.contentHidden -> item {
            ProfileMessage(Icons.LockW500Rounded, Res.string.profile__private, Res.string.profile__private_hint)
        }
        // Fills the screen, so once the header has scrolled away the tabs stay under the bar.
        uiState.user != null -> item(key = "tabs") {
            ProfilePager(userId, uiState, viewModels, onNavigate, Modifier.fillParentMaxHeight())
        }
    }
}
