plugins {
    id("base-conventions")
    id("game-cache-test-conventions")
    id("integration-test-suite")
}

dependencies {
    implementation(projects.api.attr)
    implementation(projects.content.quest)
    implementation(projects.content.skills.infernalTools)
    implementation(projects.content.skills.utils)
}
