plugins {
    id("base-conventions")
    id("game-cache-test-conventions")
    id("integration-test-suite")
}

dependencies {
    implementation(projects.api.scriptAdvanced)
    implementation(projects.content.quest)
    implementation(projects.content.travel.mapTransports)
    testImplementation(projects.api.invPlugin)
    testImplementation(projects.api.gameProcess)
    testImplementation(projects.api.invStorage)
    testImplementation(projects.api.registry)
    integrationImplementation(projects.api.net)
    integrationImplementation(projects.api.shops)
    integrationImplementation(projects.content.quest)
    integrationImplementation(projects.engine.game)
}
