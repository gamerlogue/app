package it.maicol07.gamerlogue.core

/**
 * OS login-item toggle (desktop only). Null on platforms that don't expose a start-at-login setting.
 */
interface AutoLaunchControl {
    val isEnabled: Boolean
    val isBlockedBySystem: Boolean
    fun setEnabled(enabled: Boolean): Boolean
    fun openSystemSettings(): Boolean
}

expect fun autoLaunchControl(): AutoLaunchControl?
