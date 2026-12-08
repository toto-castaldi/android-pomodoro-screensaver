import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Release signing (REQ-NFR-005, docs/design/configuration.md): the Gradle property pomodoro.signing names a
// properties file outside the repository with storeFile, storePassword, keyAlias and keyPassword. Without it,
// or with an incomplete file, only the release build fails, with the reason; the other builds are unchanged.
val signingKeys = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
val signingPath = providers.gradleProperty("pomodoro.signing").orNull?.trim()?.takeIf { it.isNotEmpty() }

// A path may start with ~/; a relative path is resolved against base.
fun resolvePath(path: String, base: File): File {
    val expanded = if (path.startsWith("~/")) System.getProperty("user.home") + path.substring(1) else path
    return File(expanded).let { if (it.isAbsolute) it else base.resolve(expanded) }
}
val signingFile = signingPath?.let { resolvePath(it, rootDir) }
val signing: Properties? = signingFile?.takeIf { it.isFile }?.let { file ->
    Properties().apply { file.inputStream().use(::load) }
}
val signingError: String? = when {
    signingFile == null ->
        "Release signing is not configured: set the Gradle property pomodoro.signing (for example in " +
            "~/.gradle/gradle.properties) to the path of a properties file with ${signingKeys.joinToString()}. " +
            "See docs/design/configuration.md."

    signing == null -> "Release signing file not found: $signingFile (Gradle property pomodoro.signing)."

    else -> signingKeys.filter { signing.getProperty(it).isNullOrBlank() }.takeIf { it.isNotEmpty() }?.let {
        "Release signing file $signingFile lacks: ${it.joinToString()}."
    } ?: resolvePath(signing.getProperty("storeFile"), signingFile.parentFile).takeUnless { it.isFile }?.let {
        "Keystore not found: $it (storeFile in $signingFile)."
    }
}

val checkReleaseSigning = tasks.register("checkReleaseSigning") {
    description = "Fails the release build when its signing is not configured (REQ-NFR-005)."
    val error = signingError
    doLast { if (error != null) throw GradleException(error) }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(checkReleaseSigning) }

// versionName is the backlog version in the version catalog; versionCode is derived from it as
// major * 10000 + minor * 100 + patch, so every release installs as an update of the previous one.
// The Gradle property pomodoro.versionNameSuffix (e.g. "+main.abc1234") only marks the pre-release of
// main; versionCode is unchanged, so the pre-release still installs over the last release.
val appVersion = libs.versions.app.version.get()
val appVersionNameSuffix = providers.gradleProperty("pomodoro.versionNameSuffix").orNull.orEmpty()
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
        versionName = appVersion + appVersionNameSuffix
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Release durations 25'/5'/15' (docs/design/test-strategy.md): only the debug build shortens them.
        buildConfigField("boolean", "SHORT_PHASES", "false")
    }

    signingConfigs {
        if (signingError == null && signing != null) {
            create("release") {
                storeFile = resolvePath(signing.getProperty("storeFile"), signingFile!!.parentFile)
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        // The debug app installs beside the official one (REQ-NFR-007), with its own name in
        // src/debug/res, and shortens the phases for the manual checks on the Pixel.
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("boolean", "SHORT_PHASES", "true")
        }
        // Signed with the key of pomodoro.signing and optimized with R8 (REQ-NFR-005); no app rules are needed.
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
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
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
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
