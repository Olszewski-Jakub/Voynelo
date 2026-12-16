// Root aggregator. Backend and mobile are independent included builds.
tasks.register("test") {
    dependsOn(gradle.includedBuild("backend").task(":app:test"))
    dependsOn(gradle.includedBuild("mobile").task(":shared:testDebugUnitTest"))
}

tasks.register("verify") {
    dependsOn(gradle.includedBuild("backend").task(":app:check"))
    dependsOn(gradle.includedBuild("mobile").task(":androidApp:assembleDebug"))
    dependsOn(gradle.includedBuild("mobile").task(":shared:allTests"))
}
