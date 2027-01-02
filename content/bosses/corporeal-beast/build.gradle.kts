plugins {
    id("base-conventions")
    id("game-cache-test-conventions")
    id("integration-test-suite")
}

dependencies {
    implementation(projects.api.areaChecker)
    implementation(projects.content.travel.mapTransports)
    implementation(projects.api.bosses)
    implementation(projects.api.combat.combatCommons)
    implementation(projects.api.config)
    implementation(projects.api.death)
    implementation(projects.api.mechanics.toxins)
    implementation(projects.api.npc)
    implementation(projects.api.player)
    implementation(projects.api.random)
    implementation(projects.api.repo)
    implementation(projects.content.other.pets)
    integrationImplementation(projects.api.bosses)
    integrationImplementation(projects.api.hitPlugin)
    integrationImplementation(projects.api.death)
    integrationImplementation(projects.api.player)
}
