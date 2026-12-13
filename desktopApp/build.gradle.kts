import dev.nucleusframework.desktop.application.dsl.TargetFormat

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

dependencies {
    implementation(project(":sharedUI"))
    implementation(libs.compose.resources)
    implementation(libs.nucleus.application)
    implementation(libs.sketch)
}

nucleus.application {
    mainClass = "$appPackageName.MainKt"
    jvmArgs("--enable-native-access=ALL-UNNAMED")

    nativeDistributions {
        // On Windows the in-app updater installs the NSIS build: the only one electron-builder writes block maps for, so
        // an update downloads just the blocks that changed.
        targetFormats(TargetFormat.Dmg, TargetFormat.Nsis, TargetFormat.Deb)
        packageName = appPackageName
        packageVersion = distributionVersion
        homepage = "https://gamerlogue.maicol07.it"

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
        }
        macOS {
            iconFile.set(project.file("src/main/resources/AppIcon.icns"))
            bundleID = appPackageName
            // jpackage rejects a major version of 0 on macOS, so 0.x builds ship as 1.x until the first 1.0.0 tag.
            packageVersion = distributionVersion.removePrefix("0.").let {
                if (it == distributionVersion) it else "1.$it"
            }
        }
    }
}

// The compose.desktop block only covers `run` and the packaged distributions; hot-reload runs through its own
// JavaExec task, which needs the same flag.
tasks.withType<JavaExec>().configureEach {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}
