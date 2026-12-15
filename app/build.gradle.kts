import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Version comes from version.properties (the CI can override it with -PversionName / -PversionCode)
val versionProps = Properties().apply {
    rootProject.file("version.properties").inputStream().use { load(it) }
}
val appVersionName: String =
    providers.gradleProperty("versionName").orNull ?: versionProps.getProperty("VERSION_NAME")
val appVersionCode: Int =
    providers.gradleProperty("versionCode").orNull?.toInt() ?: versionProps.getProperty("VERSION_CODE").toInt()

// Release signing from environment variables (set by the GitHub workflow from secrets)
val keystorePath: String? = System.getenv("NT_KEYSTORE_PATH")

android {
    namespace = "com.sanobld.nothingtools"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sanobld.nothingtools"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
    }

    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("NT_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("NT_KEY_ALIAS")
                keyPassword = System.getenv("NT_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (keystorePath != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Screenshot tests run on the JVM (Robolectric draws the real screens)
    testOptions {
        unitTests.isIncludeAndroidResources = true
        // -Proborazzi.test.record=true writes the screenshots to app/build/outputs/roborazzi
        unitTests.all {
            it.systemProperty("roborazzi.test.record", providers.gradleProperty("roborazzi.test.record").orNull ?: "false")
            // Robolectric downloads its Android jars at test time. Maven Central refuses these
            // downloads from CI runners too often (rate limit), so they come from Google's mirror of it.
            it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2/")
            it.systemProperty("robolectric.dependency.repo.id", "google-maven-central")
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // Nothing Glyph SDK, when present in app/libs (downloaded by CI or scripts/glyph-sdk.sh)
    implementation(fileTree("libs") { include("*.aar") })
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.icons.extended)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
}
