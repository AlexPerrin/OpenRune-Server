plugins {
    id("base-conventions")
}

// Our fork's own checks, run by ./check. On staging only: never part of an upstream PR.
tasks.register<JavaExec>("symbols") {
    group = "verification"
    description = "Every gameval the source names has a definition in the built cache"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("org.rsmod.api.checks.SymbolsKt")
    workingDir = rootProject.projectDir
    maxHeapSize = "2g"
}
