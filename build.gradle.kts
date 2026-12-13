plugins {
    alias(libs.plugins.kotlin.multiplatform).apply(false)
    alias(libs.plugins.compose.compiler).apply(false)
    alias(libs.plugins.compose.multiplatform).apply(false)
    alias(libs.plugins.android.application).apply(false)
    alias(libs.plugins.android.kmp.library).apply(false)
    alias(libs.plugins.android.test).apply(false)
    alias(libs.plugins.androidx.baselineprofile).apply(false)
    alias(libs.plugins.kotlin.jvm).apply(false)
    alias(libs.plugins.kotlinx.serialization).apply(false)
    alias(libs.plugins.buildConfig).apply(false)
    alias(libs.plugins.compose.hot.reload) apply false
    alias(libs.plugins.nucleus) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.git.semantic.versioning) apply false
    alias(libs.plugins.git.semantic.versioning.base) apply false
    alias(libs.plugins.detekt) apply false
    // Declared here so its kotlin-gradle-plugin-api doesn't shadow KGP's in the sharedUI script classpath.
    alias(libs.plugins.koin.compiler) apply false
}

// Single SARIF for GitHub code scanning
val detektReportMerge = tasks.register<dev.detekt.gradle.report.ReportMergeTask>("detektReportMerge") {
    output = layout.buildDirectory.file("reports/detekt/merge.sarif")
}

subprojects {
    apply(plugin = rootProject.libs.plugins.detekt.get().pluginId)

    extensions.configure<dev.detekt.gradle.extensions.DetektExtension> {
        config.setFrom(rootProject.file("detekt.yml"))
        buildUponDefaultConfig = true
        allRules = false
        basePath = rootProject.layout.projectDirectory
    }

    dependencies {
        "detektPlugins"(rootProject.libs.detekt.ktlintWrapper)
        "detektPlugins"(rootProject.libs.detekt.composeRules)
        "detektPlugins"(rootProject.libs.detekt.compilerRules)
    }

    // KSP, BuildConfig and Compose resources output
    val generatedDir = layout.buildDirectory.get().asFile
    tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
        exclude { it.file.startsWith(generatedDir) }
        reports {
            sarif.required = true
            html.required = true
        }
        finalizedBy(detektReportMerge)
    }
}

// Type-resolved (full) tasks where the target supports it (JVM/Android); web source sets get light analysis.
val detektTargets = listOf(
    ":sharedUI" to "MainJvm",
    ":sharedUI" to "TestJvm",
    ":sharedUI" to "MainAndroid",
    ":sharedUI" to "WebMainSourceSet",
    ":androidApp" to "BetaDebug",
    ":desktopApp" to "Main",
    ":webApp" to "CommonMainSourceSet",
)

// Plain paths (no task dependency), so merging does not pull in every variant task
detektReportMerge.configure {
    input.from(
        detektTargets.map { (project, target) ->
            project(project).layout.buildDirectory.file("reports/detekt/${target.replaceFirstChar(Char::lowercase)}.sarif")
        },
    )
}

tasks.register("detektAll") {
    group = "verification"
    dependsOn(detektTargets.map { (project, target) -> "$project:detekt$target" })
}
