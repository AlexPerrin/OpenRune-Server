plugins {
    id("base-conventions")
    id("integration-test-suite")
}

dependencies {
    implementation(projects.content.interfaces.makeover)
    integrationImplementation(projects.engine.coroutine)
}
