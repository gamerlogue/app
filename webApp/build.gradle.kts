plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    js {
        browser()
        binaries.executable()
    }

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":sharedUI"))
        }
        // The minifier of webpack.config.d/esbuildMinify.js.
        jsMain.dependencies { npmDev("esbuild", "0.28.2") }
    }
}

// The production minifier ran out of the default Node heap on CI (ERR_WORKER_OUT_OF_MEMORY).
tasks.withType<org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpack>().configureEach {
    nodeArgs += "--max-old-space-size=8192"
}
