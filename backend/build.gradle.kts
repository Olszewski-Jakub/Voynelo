plugins {
    alias(libs.plugins.kotlin.jvm) apply false // pragma: allowlist secret
    alias(libs.plugins.kotlin.spring) apply false // pragma: allowlist secret
    alias(libs.plugins.spring.boot) apply false // pragma: allowlist secret
    alias(libs.plugins.spring.dependency.management) apply false // pragma: allowlist secret
}

allprojects {
    group = "com.sethlen.voynelo" // pragma: allowlist secret
    version = "0.1.0-SNAPSHOT"
}

subprojects {
    plugins.withId("org.jetbrains.kotlin.jvm") {
        extensions.configure<JavaPluginExtension>("java") {
            // ensured in modules
        }
        configurations.configureEach {
            resolutionStrategy.eachDependency {
                if (requested.group == "org.jetbrains.kotlin") {
                    useVersion("2.5.0")
                    because("Align Kotlin artifacts with the compiler plugin (Spring BOM pins 1.9.x)")
                }
            }
        }
    }
}
