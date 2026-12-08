package it.maicol07.gamerlogue.ui.views.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.shared_link__not_found
import gamerlogue.sharedui.generated.resources.shared_link__title
import io.github.fopwoc.nav3ksp.annotation.Branch
import it.maicol07.gamerlogue.services.SharedLinkResolver
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * Text another app shared to this one: the game its link names replaces this screen once found, so going back skips
 * it. A link that names no game this app can find stays here and says so.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun SharedLinkView(text: String) {
    val navigationState = LocalNavigationState.current
    val resolver = koinInject<SharedLinkResolver>()
    var notFound by remember(text) { mutableStateOf(false) }
    LaunchedEffect(text) {
        val destination = resolver.resolve(text)
        if (destination == null) {
            notFound = true
        } else {
            navigationState.backStack.removeLast()
            navigationState.backStack.add(destination)
        }
    }
    ScreenScaffold(title = Res.string.shared_link__title) {
        Box(Modifier.fillMaxSize().padding(Dimens.ScreenPadding), contentAlignment = Alignment.Center) {
            if (notFound) {
                Text(stringResource(Res.string.shared_link__not_found), textAlign = TextAlign.Center)
            } else {
                LoadingIndicator()
            }
        }
    }
}
