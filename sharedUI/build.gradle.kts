import com.google.devtools.ksp.gradle.KspAATask
import io.github.kingsword09.symbolcraft.model.SymbolVariant
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import java.util.Properties

val appPackageName = project.findProperty("appPackageName").toString()

val localProperties = Properties().apply {
    // Missing on CI jobs that don't create it (e.g. GitHub's automatic dependency submission)
    project.rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}

plugins {
    alias(libs.plugins.kotlin.multiplatform) // Must be first
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.buildConfig)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.symbolCraft)
    alias(libs.plugins.koin.compiler)
    alias(libs.plugins.git.semantic.versioning.base)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xcollection-literals",
            "-Xexpect-actual-classes",
            "-Xstrict-equality-for-structural-classes"
        )
    }

    android {
        namespace = "$appPackageName.shared"

        compileSdk {
            version = release(project.findProperty("androidCompileSdk")!!.toString().toInt()) {
                minorApiLevel = project.findProperty("androidCompileSdkMinor")?.toString()?.toInt()
            }
        }
        minSdk = project.findProperty("androidMinSdk")!!.toString().toInt()

        androidResources.enable = true
        compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }

        withHostTest {}
    }

    jvm()

    js {
        browser()
        // The tests reach Skiko through Compose UI, and only an executable bundles its runtime with webpack:
        // without one, checkComposeUiTestConfigurationForJs fails the JS tests (CMP-4906).
        binaries.executable()
    }
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        // Same as js: the Compose UI tests need the Skiko runtime bundled by an executable.
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.runtime)
            api(libs.compose.ui)
            api(libs.compose.foundation)
            api(libs.compose.resources)
            api(libs.compose.ui.tooling.preview)
            api(libs.compose.material3)

            implementation(libs.compose.animation)
            implementation(libs.compose.material3.adaptive.navigation.suite)
            implementation(libs.androidx.lifecycle.viewmodel.navigation3)
            implementation(libs.androidx.material3.adaptive.navigation3)
            implementation(libs.androidx.navigation3.ui)
            // api: App() takes a NavKey, so the apps compiling against it need the type too.
            api(libs.androidx.navigation3.runtime)
            implementation(libs.nav3ksp)
            implementation(libs.nav3ksp.annotation)
            api(libs.kermit)
            // api: the Android app initializes it and forwards the notification intents.
            api(libs.kmpnotifier.push.firebase)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.serialization)
            implementation(libs.ktor.serialization.json)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.client.auth)
            implementation(libs.okio)
            implementation(libs.datastore.core.okio)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            api(libs.koin.annotations)
            implementation(libs.materialKolor)
            implementation(libs.multiplatform.settings)
            implementation(libs.reorderable)
            implementation(libs.richeditor)
            implementation(libs.ksoup.html)
            implementation(libs.emoji.compose.m3)
            implementation(libs.sketch)
            implementation(libs.sketchHttp)
            implementation(libs.igdbclient.ktor)
            implementation(libs.kotlin.result)
            implementation(libs.mp.stools)
            implementation(libs.kotlinx.datetime.ext)
            implementation(libs.zoomimage.compose)
            implementation(libs.filekit.core)
            implementation(libs.filekit.dialogs)
            implementation(libs.spraypaintkt.core)
            implementation(libs.spraypaintkt.ktor)
            implementation(libs.spraypaintkt.annotation)
            implementation(libs.platformtools.core)
            api(libs.platformtools.darkmodedetector)
            implementation(libs.composeSettings.ui)
            implementation(libs.composeSettings.ui.extended)
            implementation(libs.composeSettings.ui.expressive)
            implementation(libs.multiplatform.settings.coroutines)
            implementation(libs.multiplatform.settings.make.observable)
            implementation(libs.flagpack.compose)
            // Backup encryption: JDK on Android/desktop, WebCrypto on the web.
            implementation(libs.cryptography.core)
            implementation(libs.cryptography.provider.optimal)
            implementation(libs.nucleus.share)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }

        // Unit tests run on the JVM (Kotest + JUnit Platform); kept off the JS target.
        jvmTest.dependencies {
            implementation(libs.kotest.runner.junit5)
            implementation(libs.kotest.assertions.core)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.multiplatform.settings.test)
            implementation(libs.okio.fakefilesystem)
            // Compose UI tests: runComposeUiTest on the desktop Skiko renderer, no emulator or browser.
            implementation(libs.compose.ui.test)
            // sealedSubclasses needs kotlin-reflect on the JVM (NavEntriesCoverageTest).
            implementation(kotlin("reflect"))
            implementation(libs.nucleus.updater.testing)
        }

        androidMain.dependencies {
            implementation(libs.androidx.appcompat)
            implementation(libs.androidx.browser)
            implementation(libs.compose.webview)
            implementation(libs.compose.ui.tooling)
            implementation(libs.androidx.activityCompose)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.mlkit.genai.prompt)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.systemUIBarsTweaker)
            implementation(libs.slf4j.api)
            implementation(libs.slf4j.android)
            // Background sync: the scheduled and change-triggered runs, and Koin started outside the composition.
            implementation(libs.androidx.work.runtime)
            implementation(libs.koin.android)
            implementation(libs.play.app.update.ktx)
            implementation(libs.play.review.ktx)
            // Home screen widgets.
            implementation(libs.androidx.glance.appwidget)
        }

        jvmMain.dependencies {
            // compose.ui already ships the Skiko runtime for every desktop OS (skiko-awt-runtime-all).
            implementation(libs.compose.ui)
            implementation(libs.kotlinx.coroutines.swing)
            // The animated emoji (Lottie) of Emoji.kt, with its natives for every desktop OS.
            implementation(libs.skiko.skottie)
            implementation(libs.skiko.skottie.runtime.all)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.logback.classic)
            // Translation models on the device; its natives for the other systems are dropped by desktopApp.
            implementation(libs.litertlm.jvm)
            // OS credential store for the desktop session token (Windows Credential Manager,
            // macOS Keychain, Linux Secret Service). JVM-only by design: Android has AccountManager.
            implementation(libs.java.keyring)
            implementation(libs.nucleus.application)
            implementation(libs.nucleus.window.material3)
            implementation(libs.nucleus.tray)
            implementation(libs.nucleus.tray.app)
            implementation(libs.nucleus.notification)
            implementation(libs.nucleus.webview)
            implementation(libs.nucleus.updater)
            implementation(libs.nucleus.system.color)
            implementation(libs.nucleus.autolaunch)
            implementation(libs.nucleus.launcher.windows)
            implementation(libs.nucleus.launcher.macos)
            implementation(libs.nucleus.launcher.linux)
            implementation(libs.nucleus.taskbar.progress.tao)
            implementation(libs.nucleus.menu.macos)
            implementation(libs.nucleus.linux.hidpi)
            implementation(libs.nucleus.widget.runtime)
            implementation(libs.nucleus.widget.windows)
            implementation(libs.nucleus.widget.macos)
        }

        webMain.dependencies {
            implementation(libs.ktor.client.js)
            implementation(libs.skiko.skottie)
            // Browser history and address bar bound to the navigation (BrowserHistory.web.kt).
            implementation(libs.navigation3.browser)
        }
    }

    targets
        .withType<KotlinNativeTarget>()
        .matching { it.konanTarget.family.isAppleFamily }
        .configureEach {
            binaries {
                framework {
                    baseName = "SharedUI"
                    isStatic = true
                }
            }
        }

    sourceSets.named("commonMain").configure {
        kotlin.srcDirs(
            "build/generated/ksp/metadata",
            "build/generated/source/symbolcraft/commonMain/kotlin"
        )
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.ui.tooling)
    add("kspCommonMainMetadata", libs.spraypaintkt.processor)
    add("kspCommonMainMetadata", libs.nav3ksp.processor)
}

// Kotest's JUnit5 runner needs the JUnit Platform on the JVM test task.
tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

// Koin compiler plugin 1.2.x validates every get<T>() in a compilation that calls startKoin, but a test compilation
// cannot see main's definitions, so the DI tests fail with KOIN-D002 (InsertKoinIO/koin-compiler-plugin#58, milestone
// 1.2.2). Those tests resolve the real graph at runtime, so compile safety is switched off for this task only; the
// option can't be set per compilation, hence rewriting it, as suggested in koin-compiler-plugin#105. Drop on 1.2.2+.
tasks.named<org.jetbrains.kotlin.gradle.tasks.AbstractKotlinCompile<*>>("compileTestKotlinJvm") {
    doFirst {
        val task = this as org.jetbrains.kotlin.gradle.tasks.AbstractKotlinCompile<*>
        task.pluginOptions.set(
            task.pluginOptions.get().map { config ->
                org.jetbrains.kotlin.gradle.plugin.CompilerPluginConfig().apply {
                    config.allOptions().forEach { (pluginId, options) ->
                        options.forEach { option ->
                            val koinSafety = pluginId == "io.insert-koin.compiler.plugin" && option.key == "compileSafety"
                            val override = org.jetbrains.kotlin.gradle.plugin.SubpluginOption("compileSafety", "false")
                            addPluginArgument(pluginId, if (koinSafety) override else option)
                        }
                    }
                }
            }
        )
    }
}

tasks.withType<KspAATask>().configureEach {
    dependsOn(tasks.named("generateSymbolCraftIcons"))
    if (name != "kspCommonMainKotlinMetadata") {
        dependsOn("kspCommonMainKotlinMetadata")
    }
}

buildConfig {
    packageName = appPackageName

    // The same git-derived version the Android and desktop apps are built with, compared against release tags.
    buildConfigField("APP_VERSION", gitSemVer.computeVersion())
    // Names the folder its native library is extracted to.
    buildConfigField("LITERTLM_VERSION", libs.versions.litertlm.get())

    buildConfigField(
        "it.maicol07.gamerlogue.AppEnvironment",
        "APP_ENV",
        "AppEnvironment.${
            (
                localProperties.getOrDefault(
                    "APP_ENV",
                    "local"
                ) as String
                ).uppercase()
        }"
    )

    val composeResourcesDir = file("src/commonMain/composeResources")
    val availableLanguages = listOf("en") + (
        composeResourcesDir.listFiles()
            ?.filter { it.isDirectory && it.name.startsWith("values-") }
            ?.map { it.name.removePrefix("values-") }
            ?: emptyList()
        )
    buildConfigField(
        "kotlin.collections.Map<String, androidx.compose.ui.text.intl.Locale>",
        "AVAILABLE_LANGUAGES",
        "mapOf(${availableLanguages.joinToString(", ") { "\"$it\" to Locale(\"$it\")" }})"
    )
}

symbolCraft {
    outputDirectory = "build/generated/source/symbolcraft/commonMain/kotlin"
    cacheEnabled = true
    generatePreview = false

    val icons = listOf(
        "add",
        "android_wifi_3_bar_alert",
        "arrow_back",
        "arrow_forward",
        "balance",
        "book_4",
        "bookmark",
        "business_center",
        "calendar_month",
        "category",
        "celebration",
        "check",
        "check_circle",
        "close",
        "code",
        "comedy_mask",
        "content_copy",
        "contrast",
        "conversion_path",
        "date_range",
        "delete",
        "description",
        "devices",
        "download",
        "edit",
        "error",
        "explosion",
        "explore",
        "family_star",
        "flutter_dash",
        "folder",
        "grid_4x4",
        "group",
        "help",
        "history",
        "hourglass",
        "info",
        "inventory_2",
        "joystick",
        "keyboard_arrow_down",
        "keyboard_arrow_right",
        "layers",
        "language",
        "linked_services",
        "link",
        "link_off",
        "lips",
        "lightbulb",
        "local_fire_department",
        "login",
        "logout",
        "more_vert",
        "music_note",
        "mystery",
        "newsstand",
        "open_in_new",
        "palette",
        "partner_heart",
        "pause_circle",
        "person",
        "person_heart",
        "playground",
        "play_circle",
        "playing_cards",
        "publish",
        "quiz",
        "rate_review",
        "refresh",
        "rocket",
        "schedule",
        "science",
        "school",
        "search",
        "search_off",
        "settings",
        "share",
        "shield",
        "skeleton",
        "simulation",
        "sort",
        "sports_and_outdoors",
        "sports_martial_arts",
        "sports_baseball",
        "sports_motorsports",
        "stadium",
        "star",
        "star_shine",
        "storefront",
        "strategy",
        "style",
        "swords",
        "sword_rose",
        "sync",
        "system_update",
        "tactic",
        "tag",
        "theater_comedy",
        "thumb_up",
        "timer",
        "toys_and_games",
        "translate",
        "trophy",
        "tune",
        "undo",
        "arrow_downward",
        "arrow_upward",
        "domain",
        "dns",
        "settings_backup_restore",
        "warning",
        "upcoming",
        "visibility",
        "wand_stars",
        "web_traffic",
        "add_reaction",
        "block",
        "chat_bubble",
        "favorite",
        "flag",
        "format_list_bulleted",
        "lock",
        "notifications",
        "notification_add",
        "notifications_active",
        "person_add",
        "person_remove",
        "playlist_add",
        "reply",
        "save",
        "select_all",
        "checklist",
        "drive_file_move",
        "drag_indicator",
        "edit_note",
        "format_bold",
        "format_italic",
        "format_strikethrough",
        "format_list_numbered",
        "send",
        "visibility_off"
    )

    @Suppress("SpreadOperator")
    materialSymbols(*icons.toTypedArray()) {
        bothFills(500, SymbolVariant.ROUNDED)
//        bothFills(700, SymbolVariant.ROUNDED)
    }

    val mdiIcons = listOf(
        "knife",
        "ninja",
        "pistol",
        "tank",
        "unicorn-variant"
    )
    @Suppress("SpreadOperator")
    externalIcons(*mdiIcons.toTypedArray(), libraryName = "mdi") {
        // Pinned and redirect-free: esm.sh now 302s `@latest`, which SymbolCraft does not follow.
        urlTemplate = "https://cdn.jsdelivr.net/npm/@mdi/svg@7.4.47/svg/{name}.svg"
    }

    val brandIcons = listOf(
        "android",
        "apple",
        "atari",
        "commodore",
        "discord",
        "ea",
        "epicgames",
        "facebook",
        "fandom",
        "github",
        "gogdotcom",
        "igdb",
        "instagram",
        "ios",
        "linux",
        "macos",
        "meta",
        "metacritic",
        "oculus",
        "opencritic",
        "playstation",
        "playstation2",
        "playstation3",
        "playstation4",
        "playstation5",
        "playstationvita",
        "reddit",
        "sega",
        "steam",
        "steamdeck",
        "twitch",
        "ubisoft",
        "wikipedia",
        "x",
        "youtube"
    )
    @Suppress("SpreadOperator")
    externalIcons(*brandIcons.toTypedArray(), libraryName = "simple-icons") {
        urlTemplate = "https://simpleicons.org/icons/{name}.svg"
    }

    val brandLogos = listOf(
        "windows",
        "xbox"
    )
    @Suppress("SpreadOperator")
    externalIcons(*brandLogos.toTypedArray(), libraryName = "svgl") {
        urlTemplate = "https://api.svgl.app/svg/{name}.svg"
    }

    applyOkioJsTestWorkaround()
}

// https://github.com/square/okio/issues/1163
fun Project.applyOkioJsTestWorkaround() {
    plugins.withId("org.jetbrains.kotlin.multiplatform") {
        val applyNodePolyfillPlugin by lazy {
            tasks.register("applyNodePolyfillPlugin") {
                description = "Applies the NodePolyfillPlugin to the webpack config for JS tests, if not already applied."
                val applyPluginFile = projectDir
                    .resolve("webpack.config.d/applyNodePolyfillPlugin.js")
                onlyIf {
                    !applyPluginFile.exists()
                }
                doLast {
                    applyPluginFile.parentFile.mkdirs()
                    applyPluginFile.writeText(
                        """
                        const NodePolyfillPlugin = require("node-polyfill-webpack-plugin");
                        config.plugins.push(new NodePolyfillPlugin());
                        """.trimIndent(),
                    )
                }
            }
        }

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets {
                targets.configureEach {
                    compilations.configureEach {
                        if (platformType == KotlinPlatformType.js && name == "test") {
                            tasks
                                .getByName(compileKotlinTaskName)
                                .dependsOn(applyNodePolyfillPlugin)
                        }
                    }
                }
                jsTest {
                    dependencies {
                        npmDev("node-polyfill-webpack-plugin", "^2.0.1")
                    }
                }
            }
        }
    }
}
