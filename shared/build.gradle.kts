plugins {
    kotlin("jvm")
    alias(libs.plugins.serialization)
}

dependencies {
    api(libs.wgtunnel.parser)
    // Windows account, ACL and registry calls, so no whoami, icacls or reg process is started
    implementation(libs.wgtunnel.backend)
    implementation(libs.kotlinx.serialization)
    implementation(libs.nucleus.core.runtime)

    // Logging
    implementation(libs.kermit)

    implementation(libs.kotlinx.coroutines.core)

    // Backoff
    implementation(libs.kotlin.retry)

    testImplementation(kotlin("test"))
}

tasks.test { useJUnitPlatform() }
