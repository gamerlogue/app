import dev.nucleusframework.desktop.application.dsl.NativeImageOptimization
import dev.nucleusframework.desktop.application.dsl.TargetFormat
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

val appPackageName = project.findProperty("appPackageName").toString()

plugins {
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.hot.reload)
    alias(libs.plugins.nucleus)
    alias(libs.plugins.git.semantic.versioning.base)
}

version = gitSemVer.computeVersion()

// jpackage only accepts a numeric major.minor.patch, so the pre-release identifier and build metadata that git-semver
// appends (e.g. 0.1.0-dev01+abc1234) are dropped here.
val distributionVersion = version.toString().substringBefore('-').substringBefore('+')

/**
 * Nucleus merges the dependency jars into one for native-image but keeps their signature files, which then no longer
 * match and make native-image refuse the merged jar ("Invalid signature file digest"). Signed jars (hkdf, which the
 * Linux keyring pulls in) are copied without them. LiteRT-LM's jar loses the native libraries of the other systems too:
 * it ships them all, over 60 MB each.
 */
abstract class StripJars : TransformAction<StripJars.Parameters> {
    interface Parameters : TransformParameters {
        /** The folder of this system's library in LiteRT-LM's jar. */
        @get:Input
        val liteRtPlatform: Property<String>
    }

    @get:InputArtifact
    abstract val inputJar: Provider<FileSystemLocation>

    override fun transform(outputs: TransformOutputs) {
        val jar = inputJar.get().asFile
        val signature = Regex("META-INF/[^/]+\\.(SF|RSA|DSA|EC)")
        val foreignLibrary = Regex("com/google/ai/edge/litertlm/jni/(?!${parameters.liteRtPlatform.get()}/).+")
        val unwanted = { entry: ZipEntry -> signature.matches(entry.name) || foreignLibrary.matches(entry.name) }
        ZipFile(jar).use { zip ->
            if (zip.entries().asSequence().none(unwanted)) {
                outputs.file(jar)
                return
            }
            ZipOutputStream(outputs.file(jar.name).outputStream()).use { out ->
                zip.entries().asSequence().filterNot(unwanted).forEach {
                    out.putNextEntry(ZipEntry(it.name))
                    zip.getInputStream(it).use { input -> input.copyTo(out) }
                    out.closeEntry()
                }
            }
        }
    }
}

val stripped: Attribute<Boolean> = Attribute.of("stripped", Boolean::class.javaObjectType)

val liteRtPlatform = run {
    val os = System.getProperty("os.name").lowercase()
    val arch = System.getProperty("os.arch").lowercase()
    val system = if (os.startsWith("windows")) "windows" else if (os.startsWith("mac")) "darwin" else "linux"
    "$system-${if (arch == "amd64") "x86_64" else arch}"
}

dependencies {
    attributesSchema { attribute(stripped) }
    artifactTypes.getByName("jar") { attributes.attribute(stripped, false) }
    registerTransform(StripJars::class) {
        parameters.liteRtPlatform = liteRtPlatform
        from.attribute(stripped, false).attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "jar")
        to.attribute(stripped, true).attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "jar")
    }
}

configurations.runtimeClasspath { attributes.attribute(stripped, true) }

dependencies {
    implementation(project(":sharedUI"))
    implementation(libs.compose.resources)
    implementation(libs.nucleus.application)
    implementation(libs.nucleus.window.material3)
    implementation(libs.nucleus.tray.app)
    implementation(libs.nucleus.linux.hidpi)
    implementation(libs.nucleus.widget.windows)
    implementation(libs.nucleus.widget.macos)
    implementation(libs.sketch)
    implementation(libs.zoomimage.compose)
}

nucleus.application {
    mainClass = "$appPackageName.MainKt"
    jvmArgs("--enable-native-access=ALL-UNNAMED")

    // The installers ship a GraalVM native image (packageGraalvm*): it starts in under a second and needs about half
    // the memory of the JVM. Reflection, JNI and proxies the plugin can't infer are in graalvm/reachability-metadata.json,
    // recorded with runWithNativeAgent (JNA library proxies, which the agent misses, are added by hand).
    graalvm {
        isEnabled = true
        imageName = "gamerlogue"
        // CI outside releases (-PquickNativeImage): faster to compile, slower to run.
        if (providers.gradleProperty("quickNativeImage").isPresent) {
            optimization = NativeImageOptimization.QUICK_BUILD
        }
    }

    nativeDistributions {
        // On Windows the in-app updater installs the NSIS build: the only one electron-builder writes block maps for, so
        // an update downloads just the blocks that changed. AppX is added for Windows 11 widgets and App Links.
        targetFormats(TargetFormat.Dmg, TargetFormat.Nsis, TargetFormat.AppX, TargetFormat.Deb)
        packageName = appPackageName
        // The name in the Start menu, on the shortcuts and in the installer; without it they show packageName.
        appName = "Gamerlogue"
        packageVersion = distributionVersion
        homepage = "https://gamerlogue.maicol07.it"
        protocol("Gamerlogue", "gamerlogue")
        appLinks("app.gamerlogue.maicol07.it")

        linux {
            iconFile.set(project.file("src/main/composeResources/drawable/app_icon.png"))
            // electron-builder refuses a .deb without a maintainer.
            debMaintainer = "Maicol Battistini <maicolbattistini@live.it>"
        }
        windows {
            iconFile.set(project.file("src/main/resources/AppIcon.ico"))
            // Per user, so updating asks for no elevation; the folder is the user's pick, and updates keep it.
            nsis {
                oneClick = false
                perMachine = false
                allowToChangeInstallationDirectory = true
            }
            appx {
                identityName = "Maicol07.Gamerlogue"
                publisher = "CN=Maicol07"
                publisherDisplayName = "Maicol07"
                applicationId = "Gamerlogue"
            }
            widgets {
                val widgetIcon = project.file("src/main/composeResources/drawable/app_icon.png")
                widget("PlayingGames") {
                    displayName = "Playing"
                    description = "Games you are currently playing in Gamerlogue"
                    icon.set(widgetIcon)
                    preview.set(widgetIcon)
                }
                widget("UpcomingGames") {
                    displayName = "Upcoming releases"
                    description = "Upcoming games from your Gamerlogue backlog"
                    icon.set(widgetIcon)
                    preview.set(widgetIcon)
                }
            }
        }
        macOS {
            iconFile.set(project.file("src/main/resources/AppIcon.icns"))
            bundleID = appPackageName
            // jpackage rejects a major version of 0 on macOS, so 0.x builds ship as 1.x until the first 1.0.0 tag.
            packageVersion = distributionVersion.removePrefix("0.").let {
                if (it == distributionVersion) it else "1.$it"
            }
            widgets {
                widget("PlayingGames") {
                    displayName = "Playing"
                    description = "Games you are currently playing in Gamerlogue"
                }
                widget("UpcomingGames") {
                    displayName = "Upcoming releases"
                    description = "Upcoming games from your Gamerlogue backlog"
                }
            }
        }
    }
}

// The compose.desktop block only covers `run` and the packaged distributions; hot-reload runs through its own
// JavaExec task, which needs the same flag.
tasks.withType<JavaExec>().configureEach {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    // Runs from Gradle are the dev build: their own app id gives them their own WebView2 profile and single-instance
    // lock, and sharedUI's isDevBuild keeps their settings, keyring entries and data folder apart from the installed app.
    systemProperty("nucleus.app.id", "$appPackageName.dev")
}
