plugins {
    id("base-conventions")
    id("game-cache-test-conventions")
}

dependencies {
    implementation(projects.api.combat.combatCommons)
    implementation(projects.api.death)
    testImplementation(projects.api.invPlugin)
    testImplementation(projects.api.invStorage)
    testImplementation(projects.api.registry)
    testImplementation(libs.mockk)
    implementation(projects.api.dropTable)
    implementation(projects.api.dropTablePlugin)
    implementation(projects.api.pluginCommons)
    implementation(projects.api.spells)
    implementation(projects.content.drops)
    implementation(projects.api.areaChecker)
    implementation(projects.api.utils.utilsTime)
    implementation(projects.content.interfaces.bank)
    implementation(projects.content.interfaces.collectionLog)
    implementation(projects.content.other.consumables)
    implementation(projects.content.other.pets)
    implementation(projects.content.other.treasureTrails)
    implementation(projects.content.quest)
    implementation(projects.content.skills.crafting)
    implementation(projects.api.utils.utilsSkills)
    implementation(projects.content.skills.utils)
}
