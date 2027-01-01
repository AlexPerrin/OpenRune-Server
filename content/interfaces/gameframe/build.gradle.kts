plugins {
    id("base-conventions")
}

dependencies {
    implementation(projects.api.attr)
    implementation(projects.api.net)
    implementation(projects.api.scriptAdvanced)
    implementation(projects.engine.utilsBits)
}
