package it.maicol07.gamerlogue.services

import androidx.navigation3.runtime.NavKey
import dev.nucleusframework.notification.common.NotificationManager
import dev.nucleusframework.notification.common.notification
import it.maicol07.gamerlogue.core.LocalNotifier
import it.maicol07.gamerlogue.core.NotificationChannel

/**
 * Shows the OS's native notifications through Nucleus. They open nothing yet, and there are no channels: the system
 * mutes the app as a whole.
 */
object DesktopNotifier : LocalNotifier {
    override val isSupported get() = NotificationManager.isAvailable()

    // ponytail: no link to the OS notification settings (each desktop has its own); the user goes there.
    override val openSystemSettings: (() -> Unit)? = null

    override suspend fun notify(channel: NotificationChannel, tag: String, title: String, text: String, target: NavKey?) {
        notification(title = title, message = text).send()
    }
}
