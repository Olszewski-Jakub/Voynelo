plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.spotless)
}

import java.util.Properties

fun localProperties(): Properties {
    val props = Properties()
    val file = rootProject.file("local.properties")
    if (file.isFile) {
        file.reader().use { props.load(it) }
    }
    return props
}

fun mapProperty(
    name: String,
    default: String,
): String {
    val local = localProperties()
    // Prefer -P, then local.properties, then process env (MAPS_API_KEY / GOOGLE_MAPS_API_KEY), then default.
    val fromGradle = providers.gradleProperty(name).orNull
    val snake =
        buildString {
            name.forEachIndexed { index, c ->
                if (c.isUpperCase() && index > 0) append('_')
                append(c.uppercaseChar())
            }
        }
    val fromLocal = local.getProperty(name) ?: local.getProperty(snake)
    val fromEnv =
        when (name) {
            "mapsApiKey" ->
                System.getenv("MAPS_API_KEY")
                    ?: System.getenv("GOOGLE_MAPS_API_KEY")
            else -> System.getenv(snake)
        }?.takeIf { it.isNotBlank() }
    return (fromGradle ?: fromLocal ?: fromEnv ?: default).replace("\"", "")
}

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
        // Emulator → host loopback. Override: ./gradlew :androidApp:installDebug -PapiBaseUrl=http://10.0.2.2:8080 // pragma: allowlist secret
        // Physical device: adb reverse tcp:8080 tcp:8080, then -PapiBaseUrl=http://127.0.0.1:8080 // pragma: allowlist secret
        buildConfigField( // pragma: allowlist secret
            "String",
            "API_BASE_URL",
            "\"${mapProperty("apiBaseUrl", "http://10.0.2.2:8080")}\"", // pragma: allowlist secret
        )
        // Google Maps SDK credential via Gradle property mapsApiKey or local.properties (never commit a real value). // pragma: allowlist secret // gitleaks:allow
        buildConfigField(
            "String",
            "MAPS_API_KEY",
            "\"${mapProperty("mapsApiKey", "")}\"",
        ) // pragma: allowlist secret
        buildConfigField(
            "String",
            "MAP_ATTRIBUTION",
            "\"Maps © Google · Transit data as shown in Coverage / Settings\"",
        )
        manifestPlaceholders["mapsApiKey"] = mapProperty("mapsApiKey", "")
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

dependencies { // pragma: allowlist secret
    implementation(project(":shared"))
    implementation(libs.room.runtime.android)
    implementation(libs.sqlite.bundled)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose) // pragma: allowlist secret
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview) // pragma: allowlist secret
    implementation(libs.androidx.compose.material3)
    implementation("androidx.compose.material:material-icons-extended")
    implementation(libs.androidx.compose.foundation)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.core) // pragma: allowlist secret
    implementation(libs.ktor.client.content.negotiation) // pragma: allowlist secret
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.control.core)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    implementation(libs.maps.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock) // pragma: allowlist secret
}

spotless {
    kotlin {
        target("src/**/*.kt")
        ktlint("1.5.0")
        trimTrailingWhitespace()
        endWithNewline()
    }
}
