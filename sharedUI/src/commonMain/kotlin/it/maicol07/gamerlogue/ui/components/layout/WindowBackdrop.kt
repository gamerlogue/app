package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__window_backdrop_acrylic
import gamerlogue.sharedui.generated.resources.settings__window_backdrop_glass
import gamerlogue.sharedui.generated.resources.settings__window_backdrop_mica
import gamerlogue.sharedui.generated.resources.settings__window_backdrop_mica_alt
import gamerlogue.sharedui.generated.resources.settings__window_backdrop_none
import org.jetbrains.compose.resources.StringResource

/** The system material behind the desktop window; [WindowBackdropArea] is how much of the app shows it. */
enum class WindowBackdrop(val label: StringResource) {
    NONE(Res.string.settings__window_backdrop_none),
    MICA(Res.string.settings__window_backdrop_mica),
    MICA_ALT(Res.string.settings__window_backdrop_mica_alt),
    ACRYLIC(Res.string.settings__window_backdrop_acrylic),
    GLASS(Res.string.settings__window_backdrop_glass),
}

/** The parts of the app that leave their background unpainted, for the window's [WindowBackdrop] to show. */
enum class WindowBackdropArea {
    NONE,

    /** The title bar and the navigation. */
    NAVIGATION,

    /** Pages too, except the bars and headers content scrolls under. */
    APP,
}

val LocalWindowBackdropArea = staticCompositionLocalOf { WindowBackdropArea.NONE }

/** [color], or nothing where the window's material shows through the pages. */
@Composable
@ReadOnlyComposable
internal fun pageContainerColor(color: Color): Color =
    if (LocalWindowBackdropArea.current == WindowBackdropArea.APP) Color.Transparent else color
