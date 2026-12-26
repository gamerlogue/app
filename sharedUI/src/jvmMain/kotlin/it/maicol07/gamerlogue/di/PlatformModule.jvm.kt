package it.maicol07.gamerlogue.di

import com.russhwolf.settings.PreferencesSettings
import com.russhwolf.settings.Settings
import io.ktor.client.HttpClient
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.auth.AuthenticationHandler
import it.maicol07.gamerlogue.auth.JvmAuthTokenProvider
import it.maicol07.gamerlogue.auth.JvmAuthenticationHandler
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.LocalNotifier
import it.maicol07.gamerlogue.services.BackgroundWebHost
import it.maicol07.gamerlogue.services.DesktopBackgroundWebHost
import it.maicol07.gamerlogue.services.DesktopNotifier
import it.maicol07.gamerlogue.services.FileSyncStorage
import it.maicol07.gamerlogue.services.InProcessReminderScheduler
import it.maicol07.gamerlogue.services.InProcessSyncScheduler
import it.maicol07.gamerlogue.services.ReminderScheduler
import it.maicol07.gamerlogue.services.SyncScheduler
import it.maicol07.gamerlogue.services.SyncStorage
import it.maicol07.gamerlogue.services.ai.CloudKeys
import it.maicol07.gamerlogue.services.ai.FileDownloader
import it.maicol07.gamerlogue.services.ai.LiteRtAi
import it.maicol07.gamerlogue.services.ai.LocalAi
import it.maicol07.gamerlogue.services.ai.modelDownloadClient
import it.maicol07.gamerlogue.services.appDataDirectory
import it.maicol07.gamerlogue.services.backup.AppLoopBackupScheduler
import it.maicol07.gamerlogue.services.backup.BackupScheduler
import it.maicol07.gamerlogue.services.backup.BackupSecrets
import it.maicol07.gamerlogue.services.backup.JvmBackupSecrets
import it.maicol07.gamerlogue.services.isDevBuild
import it.maicol07.gamerlogue.services.modelsDirectory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okio.FileSystem
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.core.qualifier.named
import org.koin.core.scope.Scope
import java.util.prefs.Preferences

// The installed app keeps the preferences root the no-arg Settings() has always used; the dev build gets its own node.
internal actual fun platformSettings(): Settings = PreferencesSettings(
    if (isDevBuild) Preferences.userRoot().node("it/maicol07/gamerlogue/dev/settings") else Preferences.userRoot(),
)

@Module
@Configuration
actual object PlatformModule {
    @Single
    actual fun provideAuthTokenProvider(scope: Scope): AuthTokenProvider = JvmAuthTokenProvider()

    @Single
    actual fun provideAuthenticationHandler(scope: Scope): AuthenticationHandler = JvmAuthenticationHandler(
        authProvider = scope.get(),
        authClient = scope.get<HttpClient>(named("AuthHttpClient")),
        serverUrl = { scope.get<AppPreferences>().serverUrl.value },
    )

    @Single
    actual fun provideBackgroundWebHost(scope: Scope): BackgroundWebHost = DesktopBackgroundWebHost

    @Single
    actual fun provideSyncScheduler(scope: Scope): SyncScheduler =
        InProcessSyncScheduler(scope.get(), scope.get(), scope.get())

    @Single
    actual fun provideSyncStorage(scope: Scope): SyncStorage = FileSyncStorage(
        fileSystem = FileSystem.SYSTEM,
        directory = appDataDirectory() / "sync",
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
    )

    @Single
    actual fun provideLocalNotifier(scope: Scope): LocalNotifier = DesktopNotifier

    @Single
    actual fun provideReminderScheduler(scope: Scope): ReminderScheduler = InProcessReminderScheduler(scope.get())

    @Single
    actual fun provideBackupScheduler(scope: Scope): BackupScheduler = AppLoopBackupScheduler()

    @Single
    actual fun provideBackupSecrets(scope: Scope): BackupSecrets = JvmBackupSecrets()

    @Single
    actual fun provideLocalAi(scope: Scope): LocalAi = LiteRtAi(
        downloader = FileDownloader(modelDownloadClient()),
        directory = modelsDirectory(),
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
    )

    @Single
    actual fun provideCloudKeys(scope: Scope): CloudKeys = CloudKeys { JvmBackupSecrets(account = it) }
}
