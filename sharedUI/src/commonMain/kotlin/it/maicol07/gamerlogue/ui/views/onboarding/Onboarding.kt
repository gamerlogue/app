package it.maicol07.gamerlogue.ui.views.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.auth__login
import gamerlogue.sharedui.generated.resources.onboarding__account_text
import gamerlogue.sharedui.generated.resources.onboarding__account_title
import gamerlogue.sharedui.generated.resources.onboarding__appearance_text
import gamerlogue.sharedui.generated.resources.onboarding__appearance_title
import gamerlogue.sharedui.generated.resources.onboarding__back
import gamerlogue.sharedui.generated.resources.onboarding__next
import gamerlogue.sharedui.generated.resources.onboarding__notifications_action
import gamerlogue.sharedui.generated.resources.onboarding__notifications_on
import gamerlogue.sharedui.generated.resources.onboarding__notifications_text
import gamerlogue.sharedui.generated.resources.onboarding__notifications_title
import gamerlogue.sharedui.generated.resources.onboarding__reviews_text
import gamerlogue.sharedui.generated.resources.onboarding__reviews_title
import gamerlogue.sharedui.generated.resources.onboarding__services_action
import gamerlogue.sharedui.generated.resources.onboarding__services_text
import gamerlogue.sharedui.generated.resources.onboarding__services_title
import gamerlogue.sharedui.generated.resources.onboarding__signed_in
import gamerlogue.sharedui.generated.resources.onboarding__skip
import gamerlogue.sharedui.generated.resources.onboarding__start
import gamerlogue.sharedui.generated.resources.onboarding__welcome_text
import gamerlogue.sharedui.generated.resources.onboarding__welcome_title
import io.github.kdroidfilter.platformtools.Platform
import io.github.kdroidfilter.platformtools.getPlatform
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ArrowBackW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CheckCircleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.JoystickW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LinkedServicesW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LoginW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.NotificationsW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PaletteW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RateReviewW500Rounded
import it.maicol07.gamerlogue.auth.AuthenticationHandler
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.rememberNotificationPermissionRequest
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.auth.isAuthenticated
import it.maicol07.gamerlogue.ui.views.settings.categories.AppearanceSettings
import it.maicol07.gamerlogue.ui.views.settings.categories.ReviewSettings
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.abs

/** The web app has its own welcome, the invite to install the app, so the onboarding runs only in the apps. */
internal val onboardingSupported = getPlatform() != Platform.JS && getPlatform() != Platform.WASM_JS

private val IllustrationSize = 168.dp
private val IllustrationIconSize = 72.dp
private val ContentMaxWidth = 560.dp
private val DotSize = 8.dp
private val SelectedDotWidth = 24.dp
private const val ILLUSTRATION_TURN_MILLIS = 24_000
private const val FULL_TURN = 360f
private const val FADED_PAGE_ALPHA = 0.4f
private const val PAGE_RISE_FRACTION = 0.125f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private enum class OnboardingStep(
    val title: StringResource,
    val text: StringResource,
    val icon: ImageVector,
    val shape: RoundedPolygon,
) {
    WELCOME(Res.string.onboarding__welcome_title, Res.string.onboarding__welcome_text, Icons.JoystickW500Rounded, MaterialShapes.Cookie9Sided),
    APPEARANCE(
        Res.string.onboarding__appearance_title,
        Res.string.onboarding__appearance_text,
        Icons.PaletteW500Rounded,
        MaterialShapes.Flower
    ),
    REVIEWS(Res.string.onboarding__reviews_title, Res.string.onboarding__reviews_text, Icons.RateReviewW500Rounded, MaterialShapes.Clover4Leaf),
    ACCOUNT(Res.string.onboarding__account_title, Res.string.onboarding__account_text, Icons.LoginW500Rounded, MaterialShapes.Cookie6Sided),
    SERVICES(Res.string.onboarding__services_title, Res.string.onboarding__services_text, Icons.LinkedServicesW500Rounded, MaterialShapes.Gem),
    NOTIFICATIONS(
        Res.string.onboarding__notifications_title,
        Res.string.onboarding__notifications_text,
        Icons.NotificationsW500Rounded,
        MaterialShapes.Sunny
    ),
}

/**
 * The welcome tour, over the whole app until it is finished or skipped; Settings shows it again. [page] and
 * [onPageChange] keep the page above the language key, since a language picked here composes the tree again.
 */
@Composable
internal fun OnboardingHost(page: () -> Int, onPageChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    if (!onboardingSupported) return
    val preferences = koinInject<AppPreferences>()
    val done by preferences.onboardingDone.collectAsStateWithLifecycle()
    // Linking a service sets the tour aside rather than finishing it: going back from that screen returns here.
    val linkingServices = RootNavTree.LinkedServices in LocalNavigationState.current.backStack
    AnimatedVisibility(!done && !linkingServices, modifier, enter = fadeIn(), exit = fadeOut() + scaleOut(targetScale = 1.1f)) {
        Onboarding(
            initialPage = page(),
            onPageChange = onPageChange,
            onFinish = {
                preferences.setOnboardingDone(true)
                onPageChange(0)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Onboarding(initialPage: Int, onPageChange: (Int) -> Unit, onFinish: () -> Unit, modifier: Modifier = Modifier) {
    val requestNotifications = rememberNotificationPermissionRequest()
    // Fixed when the tour opens: granting the permission must not pull its page out from under the pager.
    val steps = remember {
        OnboardingStep.entries.filter { it != OnboardingStep.NOTIFICATIONS || requestNotifications != null }
    }
    val pagerState = rememberPagerState(initialPage.coerceIn(0, steps.lastIndex)) { steps.size }
    val scope = rememberCoroutineScope()
    LaunchedEffect(pagerState) { snapshotFlow { pagerState.currentPage }.collect(onPageChange) }
    val isLast = pagerState.currentPage == steps.lastIndex
    fun goTo(target: Int) {
        scope.launch { pagerState.animateScrollToPage(target) }
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = pagerState.currentPage > 0,
        onBackCompleted = { goTo(pagerState.currentPage - 1) },
    )

    Surface(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(Dimens.ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.End) {
                if (!isLast) {
                    TextButton(onClick = onFinish, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(Res.string.onboarding__skip))
                    }
                }
            }
            StepIllustration(steps, pagerState)
            HorizontalPager(pagerState, Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) { index ->
                StepPage(
                    step = steps[index],
                    requestNotifications = requestNotifications,
                    modifier = Modifier.graphicsLayer {
                        val distance = abs(pagerState.getOffsetDistanceInPages(index)).coerceAtMost(1f)
                        alpha = 1f - distance * (1f - FADED_PAGE_ALPHA)
                        translationY = distance * size.height * PAGE_RISE_FRACTION
                    },
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    if (pagerState.currentPage > 0) {
                        TextButton(onClick = { goTo(pagerState.currentPage - 1) }, shapes = ButtonDefaults.shapes()) {
                            Icon(Icons.ArrowBackW500Rounded, null)
                            Text(stringResource(Res.string.onboarding__back))
                        }
                    }
                }
                PageIndicator(steps.size, pagerState.currentPage)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    Button(
                        onClick = { if (isLast) onFinish() else goTo(pagerState.currentPage + 1) },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        AnimatedContent(isLast) { last ->
                            Text(stringResource(if (last) Res.string.onboarding__start else Res.string.onboarding__next))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StepPage(
    step: OnboardingStep,
    requestNotifications: (() -> Unit)?,
    modifier: Modifier = Modifier,
) = Column(
    modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = Dimens.ScreenPadding),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    Text(stringResource(step.title), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
    Text(
        stringResource(step.text),
        Modifier.widthIn(max = ContentMaxWidth),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(8.dp))
    val settingsModifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()
    when (step) {
        OnboardingStep.WELCOME -> Unit
        OnboardingStep.APPEARANCE -> Box(settingsModifier) { AppearanceSettings() }
        OnboardingStep.REVIEWS -> Box(settingsModifier) { ReviewSettings() }
        OnboardingStep.ACCOUNT -> if (isAuthenticated()) {
            Done(Res.string.onboarding__signed_in)
        } else {
            val authHandler = koinInject<AuthenticationHandler>()
            FilledTonalButton(onClick = authHandler::login, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.auth__login))
            }
        }
        OnboardingStep.SERVICES -> {
            val backStack = LocalNavigationState.current.backStack
            FilledTonalButton(onClick = { backStack.add(RootNavTree.LinkedServices) }, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.onboarding__services_action))
            }
        }
        OnboardingStep.NOTIFICATIONS -> if (requestNotifications == null) {
            Done(Res.string.onboarding__notifications_on)
        } else {
            FilledTonalButton(onClick = requestNotifications, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.onboarding__notifications_action))
            }
        }
    }
}

@Composable
private fun Done(label: StringResource) = Row(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Icon(Icons.CheckCircleW500Rounded, null, tint = MaterialTheme.colorScheme.primary)
    Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
}

/** A shape turning slowly that morphs into the next step's while the pager scrolls, with the step's icon on top. */
@Composable
private fun StepIllustration(steps: List<OnboardingStep>, pagerState: PagerState) {
    val morphs = remember(steps) { steps.zipWithNext { from, to -> Morph(from.shape, to.shape) } }
    val turn by rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(ILLUSTRATION_TURN_MILLIS, easing = LinearEasing), RepeatMode.Restart),
    )
    val color = MaterialTheme.colorScheme.primaryContainer
    Box(
        Modifier.size(IllustrationSize).drawWithCache {
            val path = Path()
            onDrawBehind {
                // Read here, in the draw phase: scrolling and turning only redraw.
                val position = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, morphs.size.toFloat())
                val index = position.toInt().coerceAtMost(morphs.lastIndex)
                morphs[index].toPath(position - index, size, path)
                rotate(turn) { drawPath(path, color) }
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            steps[pagerState.currentPage],
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.6f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.6f)) },
        ) { step ->
            Icon(step.icon, null, Modifier.size(IllustrationIconSize), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

/** [MaterialShapes] are normalized to the unit square, so the morph's cubics only need scaling to [size]. */
private fun Morph.toPath(progress: Float, size: Size, path: Path) {
    path.rewind()
    asCubics(progress).forEachIndexed { index, cubic ->
        if (index == 0) path.moveTo(cubic.anchor0X * size.width, cubic.anchor0Y * size.height)
        path.cubicTo(
            cubic.control0X * size.width,
            cubic.control0Y * size.height,
            cubic.control1X * size.width,
            cubic.control1Y * size.height,
            cubic.anchor1X * size.width,
            cubic.anchor1Y * size.height,
        )
    }
    path.close()
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PageIndicator(count: Int, current: Int) = Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    repeat(count) { index ->
        val selected = index == current
        val width by animateDpAsState(if (selected) SelectedDotWidth else DotSize, MaterialTheme.motionScheme.fastSpatialSpec())
        val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        Box(Modifier.size(width, DotSize).background(color, CircleShape))
    }
}
