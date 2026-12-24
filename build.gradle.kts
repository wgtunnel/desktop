import com.ncorti.ktfmt.gradle.tasks.KtfmtBaseTask
import com.ncorti.ktfmt.gradle.tasks.KtfmtCheckTask
import com.ncorti.ktfmt.gradle.tasks.KtfmtFormatTask
import org.gradle.api.plugins.JavaApplication
import org.gradle.jvm.toolchain.JavaLanguageVersion

plugins {
    alias(libs.plugins.composeHotReload) apply false
    alias(libs.plugins.jetbrainsCompose) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.buildconfig) apply false
    alias(libs.plugins.ktfmt)
    alias(libs.plugins.aboutLibraries)
    alias(libs.plugins.licensee) apply false
}

val jvmVersion = libs.versions.jvm.get().toInt()

ktfmt { kotlinLangStyle() }

fun KtfmtBaseTask.useRepoKotlinSources() {
    source = fileTree(rootDir)
    include("**/*.kt", "**/*.kts")
    exclude(
        "**/build/**",
        ".*generated.*",
        "**/winsw/**",
        "**/amneziawg-tools/**",
        "**/.gradle/**",
    )
}

tasks.register<KtfmtFormatTask>("format") {
    description = "Format Kotlin sources with the same scope as formatCheck."
    useRepoKotlinSources()
}

tasks.register<KtfmtCheckTask>("formatCheck") {
    description = "Fail if Kotlin sources would change under ./gradlew format."
    useRepoKotlinSources()
}

version = libs.versions.app.get()

allprojects {
    group = "com.zaneschepke.wireguardautotunnel"
    version = version
    plugins.withId("org.jetbrains.kotlin.jvm") {
        extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
            jvmToolchain { languageVersion.set(JavaLanguageVersion.of(jvmVersion)) }
        }
    }

    plugins.withId("org.jetbrains.kotlin.multiplatform") {
        extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension> {
            jvmToolchain { languageVersion.set(JavaLanguageVersion.of(jvmVersion)) }
        }
    }
}

subprojects {
    apply {
        plugin(rootProject.libs.plugins.ktfmt.get().pluginId)
        plugin(rootProject.libs.plugins.aboutLibraries.get().pluginId)
    }

    aboutLibraries {
        collect {
            all = true
            includePlatform = true
        }
        export {
            outputFile = file("src/jvmMain/composeResources/files/aboutlibraries.json")
            prettyPrint = true
        }
    }

    ktfmt { kotlinLangStyle() }

    // Signed dependency manifests (BouncyCastle, etc.) break GraalVM native-image
    // after they are merged into Nucleus's uber JAR. Pattern exclude() on zipTree
    // does not apply; a serializable Spec does.
    // By the archive base type, Nucleus's uber JAR task is no longer a bundling.Jar
    tasks.withType<AbstractArchiveTask>().configureEach {
        if (name.contains("UberJar", ignoreCase = true)) {
            exclude(GraalvmUberJarExcludeSpec())
            doLast(StripGraalvmUberJarAction())
        }
    }

    tasks
        .matching { it.name == "nativeImageCompile" }
        .configureEach {
            doFirst(RequireUtf8LocaleAction())
        }

    pluginManager.withPlugin("application") {
        extensions.configure<JavaApplication> {
            applicationDefaultJvmArgs += listOf("--enable-native-access=ALL-UNNAMED")
        }
    }

    tasks.withType<JavaExec>().configureEach { jvmArgs("--enable-native-access=ALL-UNNAMED") }
}

tasks.register<Delete>("clean") {
    description = "Clean"
    delete(layout.buildDirectory)
}
