package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.nav__calendar
import gamerlogue.sharedui.generated.resources.nav__discover
import gamerlogue.sharedui.generated.resources.nav__get_app
import gamerlogue.sharedui.generated.resources.nav__library
import gamerlogue.sharedui.generated.resources.nav__profile
import gamerlogue.sharedui.generated.resources.nav__settings
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CalendarMonthW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CalendarMonthW500RoundedFill
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DownloadW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ExploreW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ExploreW500RoundedFill
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.NewsstandW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.NewsstandW500RoundedFill
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PersonW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PersonW500RoundedFill
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SettingsW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SettingsW500RoundedFill
import it.maicol07.gamerlogue.ui.navigation.AppNavigationState
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** [unreadNotifications] badges the profile entry, the only place the notifications open from. */
fun NavigationSuiteScope.appNavigationItems(navigationState: AppNavigationState, unreadNotifications: Int) {
    for (item in NavBarItem.entries) {
        val selected = navigationState.currentRoot == item.navKey
        item(
            selected = selected,
            onClick = { navigationState.selectRoot(item.navKey) },
            icon = { item.Icon(selected, unreadNotifications) },
            label = { Text(stringResource(item.title)) },
        )
    }
}

/**
 * The rail of wide windows: the [appNavigationItems] destinations at the top, then Settings at the bottom, under
 * the app install invite where [onInstall] is given (the web).
 */
@Composable
fun AppNavigationRail(navigationState: AppNavigationState, unreadNotifications: Int, onInstall: (() -> Unit)?) {
    val colors = NavigationSuiteDefaults.colors()
    NavigationRail(
        containerColor = if (LocalWindowBackdropArea.current == WindowBackdropArea.NONE) {
            colors.navigationRailContainerColor
        } else {
            Color.Transparent
        },
        contentColor = colors.navigationRailContentColor,
    ) {
        val inSettings = RootNavTree.Settings in navigationState.backStack
        for (item in NavBarItem.entries) {
            val selected = !inSettings && navigationState.currentRoot == item.navKey
            NavigationRailItem(
                selected = selected,
                onClick = { navigationState.selectRoot(item.navKey) },
                icon = { item.Icon(selected, unreadNotifications) },
                label = { Text(stringResource(item.title)) },
            )
        }
        Spacer(Modifier.weight(1f))
        if (onInstall != null) {
            NavigationRailItem(
                selected = false,
                onClick = onInstall,
                icon = { Icon(Icons.DownloadW500Rounded, null) },
                label = { Text(stringResource(Res.string.nav__get_app)) },
            )
        }
        NavigationRailItem(
            selected = inSettings,
            onClick = { if (!inSettings) navigationState.backStack.add(RootNavTree.Settings) },
            icon = { Icon(if (inSettings) Icons.SettingsW500RoundedFill else Icons.SettingsW500Rounded, null) },
            label = { Text(stringResource(Res.string.nav__settings)) },
        )
    }
}

@Composable
private fun NavBarItem.Icon(selected: Boolean, unreadNotifications: Int) {
    val badge = if (this == NavBarItem.Profile) unreadNotifications else 0
    BadgedBox(badge = { if (badge > 0) Badge { Text(badge.toString()) } }) {
        Icon(if (selected) iconSelected else icon, null)
    }
}

private enum class NavBarItem(
    val navKey: NavKey,
    val icon: ImageVector,
    val iconSelected: ImageVector,
    val title: StringResource,
) {
    Discover(RootNavTree.Discover, Icons.ExploreW500Rounded, Icons.ExploreW500RoundedFill, Res.string.nav__discover),
    Library(RootNavTree.Library, Icons.NewsstandW500Rounded, Icons.NewsstandW500RoundedFill, Res.string.nav__library),
    Calendar(
        RootNavTree.Calendar,
        Icons.CalendarMonthW500Rounded,
        Icons.CalendarMonthW500RoundedFill,
        Res.string.nav__calendar,
    ),
    Profile(RootNavTree.Profile, Icons.PersonW500Rounded, Icons.PersonW500RoundedFill, Res.string.nav__profile),
}
