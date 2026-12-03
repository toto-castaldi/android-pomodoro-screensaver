// Pure logic of the Pomodoro cycle (docs/design/modules.md, MOD-002): plain Kotlin, no Android dependency.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
}

dependencies {
    testImplementation(libs.junit)
}

// The quality gate (AGENTS.md §6) names the tasks of the Android variants: they run the JVM tasks here.
tasks.register("testDebugUnitTest") {
    dependsOn(tasks.named("test"))
}
tasks.register("compileDebugKotlin") {
    dependsOn(tasks.named("compileKotlin"))
}
