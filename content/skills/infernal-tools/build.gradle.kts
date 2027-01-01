plugins {
    id("base-conventions")
    id("integration-test-suite")
}

dependencies {
    integrationImplementation(projects.api.pluginCommons)
    integrationImplementation(projects.content.skills.mining)
    integrationImplementation(projects.content.skills.woodcutting)
}
