plugins {
    id("base-conventions")
    id("integration-test-suite")
}

dependencies {
    implementation(projects.api.attr)
    implementation(projects.api.death)
    implementation(projects.api.invStorage)
    implementation(projects.api.objCharges)
    implementation(projects.content.interfaces.bank)
    implementation(projects.content.interfaces.collectionLog)
    implementation(projects.content.quest)
    implementation(projects.content.skills.infernalTools)
    implementation(projects.content.skills.utils)
    integrationImplementation(projects.api.death)
    integrationImplementation(projects.api.attr)
    integrationImplementation(projects.api.objCharges)
    integrationImplementation(projects.api.pluginCommons)
    integrationImplementation(projects.content.interfaces.bank)
    integrationImplementation(projects.content.interfaces.collectionLog)
    integrationImplementation(projects.content.skills.infernalTools)
    integrationImplementation(projects.content.other.treasureTrails)
}
