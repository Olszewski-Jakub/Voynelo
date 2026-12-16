plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false // pragma: allowlist secret
    alias(libs.plugins.kotlin.android) apply false // pragma: allowlist secret
    alias(libs.plugins.kotlin.compose) apply false // pragma: allowlist secret
    alias(libs.plugins.android.application) apply false // pragma: allowlist secret
    alias(libs.plugins.android.library) apply false // pragma: allowlist secret
    alias(libs.plugins.kotlin.serialization) apply false // pragma: allowlist secret
    alias(libs.plugins.room) apply false // pragma: allowlist secret
    alias(libs.plugins.ksp) apply false // pragma: allowlist secret
    alias(libs.plugins.spotless) apply false // pragma: allowlist secret
}
