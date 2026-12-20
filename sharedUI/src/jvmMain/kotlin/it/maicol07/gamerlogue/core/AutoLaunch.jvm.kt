package it.maicol07.gamerlogue.core

import dev.nucleusframework.autolaunch.AutoLaunch
import dev.nucleusframework.autolaunch.AutoLaunchResult
import dev.nucleusframework.core.runtime.ExecutableRuntime

private object DesktopAutoLaunchControl : AutoLaunchControl {
    override val isEnabled: Boolean get() = AutoLaunch.isEnabled()
    override val isBlockedBySystem: Boolean get() = AutoLaunch.isUserLocked()

    override fun setEnabled(enabled: Boolean): Boolean {
        val result = if (enabled) AutoLaunch.enable() else AutoLaunch.disable()
        return result == AutoLaunchResult.OK || result == AutoLaunchResult.UNCHANGED
    }

    override fun openSystemSettings(): Boolean = AutoLaunch.openSystemSettings()
}

actual fun autoLaunchControl(): AutoLaunchControl? =
    if (ExecutableRuntime.isDev()) null else DesktopAutoLaunchControl
