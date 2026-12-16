plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.spotless)
}

fun mapProperty(
    name: String,
    default: String,
): String = (providers.gradleProperty(name).orNull ?: default).replace("\"", "")

android {
    namespace = "com.sethlen.voynelo" // pragma: allowlist secret
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.sethlen.voynelo" // pragma: allowlist secret
        manifestPlaceholders["applicationName"] = ".VoyneloApp" // pragma: allowlist secret
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8080\"") // pragma: allowlist secret
        // Keyless OSM-derived vector styles; override per region/deployment with -P properties.
        buildConfigField("String", "MAP_STYLE_URL_LIGHT", "\"${mapProperty("mapStyleUrlLight", "https://tiles.openfreemap.org/styles/positron")}\"")
        buildConfigField("String", "MAP_STYLE_URL_DARK", "\"${mapProperty("mapStyleUrlDark", "https://tiles.openfreemap.org/styles/dark")}\"")
        buildConfigField(
            "String",
            "MAP_ATTRIBUTION",
            "\"${mapProperty("mapAttribution", "© OpenStreetMap contributors · © OpenMapTiles · OpenFreeMap · MapLibre")}\"",
        )
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.room.runtime.android)
    implementation(libs.sqlite.bundled)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.control.core)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    implementation(libs.maplibre.android.sdk)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
}

spotless {
    kotlin {
        target("src/**/*.kt")
        ktlint("1.5.0")
        trimTrailingWhitespace()
        endWithNewline()
    }
}
