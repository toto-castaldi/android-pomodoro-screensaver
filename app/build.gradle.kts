plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// versionName is the backlog version in the version catalog; versionCode is derived from it as
// major * 10000 + minor * 100 + patch, so every release installs as an update of the previous one.
val appVersion = libs.versions.app.version.get()
val appVersionCode = appVersion.split('.').map(String::toInt).let { (major, minor, patch) ->
    major * 10_000 + minor * 100 + patch
}

android {
    namespace = "com.totocastaldi.android.pomodoro"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.totocastaldi.android.pomodoro"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = appVersionCode
        versionName = appVersion
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Release durations 25'/5'/15' (docs/design/test-strategy.md): only the debug build shortens them.
        buildConfigField("boolean", "SHORT_PHASES", "false")
    }

    buildTypes {
        // The debug app installs beside the official one (REQ-NFR-007), with its own name in
        // src/debug/res, and shortens the phases for the manual checks on the Pixel.
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("boolean", "SHORT_PHASES", "true")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // English (default) and Italian only (REQ-NFR-001): resources of other languages, also those of the
    // libraries, are left out of the APK.
    androidResources {
        localeFilters += listOf("en", "it")
    }

    // Gate check of the string resources (REQ-NFR-001): texts written in resources or set from code,
    // translations missing or extra, format arguments that do not match. Kotlin literals passed to Compose are
    // found by the detekt rule HardcodedComposeText (:detekt-rules).
    lint {
        error += listOf(
            "HardcodedText",
            "SetTextI18n",
            "MissingTranslation",
            "ExtraTranslation",
            "StringFormatInvalid",
            "StringFormatMatches",
            "StringFormatCount"
        )
    }
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
}

dependencies {
    implementation(project(":timer"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
