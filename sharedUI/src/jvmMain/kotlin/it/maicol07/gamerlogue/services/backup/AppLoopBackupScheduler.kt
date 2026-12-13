package it.maicol07.gamerlogue.services.backup

/**
 * The desktop and the browser have no scheduler of their own: [BackupSchedule.watch] runs the backup from the app's
 * own loop, which on the desktop lasts as long as the tray icon does. Nothing is planned for a closed app.
 */
class AppLoopBackupScheduler : BackupScheduler {
    override fun plan(intervalHours: Int, needsNetwork: Boolean) = Unit
}
