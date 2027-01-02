plugins {
    id("base-conventions")
    id("integration-test-suite")
}

dependencies {
    implementation(libs.rsprot.api)
    implementation(projects.api.account)
    implementation(projects.api.attr)
    implementation(projects.api.db)
    implementation(projects.api.dbGateway)
    implementation(projects.content.interfaces.bank)

    integrationImplementation(projects.api.account)
    integrationImplementation(projects.api.net)
    integrationImplementation(projects.content.interfaces.bank)
}
