package it.maicol07.gamerlogue.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.nucleusframework.window.DecoratedWindowScope
import dev.nucleusframework.window.WindowAppearance
import dev.nucleusframework.window.WindowAppearanceMode
import dev.nucleusframework.window.WindowBackground
import dev.nucleusframework.window.WindowsBackdrop
import dev.nucleusframework.window.WindowsBackdropStyle
import dev.nucleusframework.window.styling.LocalTitleBarStyle
import dev.nucleusframework.window.styling.TitleBarStyle
import dev.nucleusframework.window.windowGlassRegion
import it.maicol07.gamerlogue.ui.components.layout.WindowBackdrop
import it.maicol07.gamerlogue.ui.theme.AppTheme

/**
 * Applies [backdrop] to the window. Call it after the title bar: the last background declared is the window's, and
 * the title bar's transparent one would lose the theme's lightness and leave the window black without a material.
 */
@Composable
internal fun DecoratedWindowScope.DesktopWindowBackdrop(backdrop: WindowBackdrop, theme: AppTheme) {
    if (backdrop == WindowBackdrop.NONE) return
    // Re-entered on a change, so it is declared again after the title bar's.
    key(backdrop) { WindowBackground(MaterialTheme.colorScheme.background) }
    when (backdrop) {
        WindowBackdrop.MICA -> WindowsBackdrop(WindowsBackdropStyle.Mica)
        WindowBackdrop.MICA_ALT -> WindowsBackdrop(WindowsBackdropStyle.MicaAlt)
        WindowBackdrop.ACRYLIC -> WindowsBackdrop(WindowsBackdropStyle.Acrylic)
        // The macOS material follows the system theme unless told otherwise.
        WindowBackdrop.GLASS -> WindowAppearance(
            when (theme.isDark) {
                null -> WindowAppearanceMode.System
                true -> WindowAppearanceMode.Dark
                false -> WindowAppearanceMode.Light
            }
        )
        WindowBackdrop.NONE -> Unit
    }
}

/** The macOS material spans the window; whatever the app paints above covers it. */
internal fun Modifier.windowGlass(backdrop: WindowBackdrop): Modifier =
    if (backdrop == WindowBackdrop.GLASS) windowGlassRegion() else this

@Composable
@ReadOnlyComposable
internal fun titleBarStyle(backdrop: WindowBackdrop): TitleBarStyle {
    val style = LocalTitleBarStyle.current
    if (backdrop == WindowBackdrop.NONE) return style
    return style.copy(
        colors = style.colors.copy(background = Color.Transparent, inactiveBackground = Color.Transparent)
    )
}
