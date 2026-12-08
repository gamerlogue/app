// Generates androidApp's baseline profile: `./gradlew :androidApp:generateBaselineProfile` with an emulator
// (API 33+) or a rooted device connected, then commit androidApp/src/main/generated/baselineProfiles.
plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "${project.findProperty("appPackageName")}.baselineprofile"
    compileSdk {
        version = release(project.findProperty("androidCompileSdk")!!.toString().toInt()) {
            minorApiLevel = project.findProperty("androidCompileSdkMinor")?.toString()?.toInt()
        }
    }

    defaultConfig {
        // Macrobenchmark's floor.
        minSdk = 28
        targetSdk = project.findProperty("androidTargetSdk")!!.toString().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunnerArguments["appPackageName"] = project.findProperty("appPackageName").toString()
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    targetProjectPath = ":androidApp"

    // Must mirror androidApp's flavors to resolve its variants.
    flavorDimensions += "default"
    productFlavors {
        create("beta") { dimension = "default" }
        create("alpha") { dimension = "default" }
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21) }
}

baselineProfile {
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}
