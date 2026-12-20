pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}

rootProject.name = "voynelo-backend" // pragma: allowlist secret

include(
    ":domain",
    ":region-config",
    ":registry",
    ":persistence",
    ":ingestion",
    ":realtime",
    ":routing",
    ":api",
    ":app",
)
