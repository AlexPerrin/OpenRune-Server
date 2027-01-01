plugins {
    id("base-conventions")
    id("game-cache-test-conventions")
}

dependencies {
    implementation(projects.api.areaChecker)
    implementation(projects.api.death)
    implementation(projects.content.quest)
    testImplementation(projects.api.invStorage)
    testImplementation(projects.api.registry)
}
