import org.jmailen.gradle.kotlinter.tasks.FormatTask
import org.jmailen.gradle.kotlinter.tasks.LintTask
import nl.littlerobots.vcu.plugin.versionSelector

plugins {
    alias(rootLibs.plugins.com.zegreatrob.tools.dashboard.test.summary)
    `kotlin-dsl`
    id("java-gradle-plugin")
    alias(libs.plugins.nl.littlerobots.version.catalog.update)
    alias(libs.plugins.org.jmailen.kotlinter)
}

kotlin {
    jvmToolchain(21)

    compilerOptions {
        allWarningsAsErrors = true
        freeCompilerArgs.add("-Xname-based-destructuring=name-mismatch")
    }
}

versionCatalogUpdate {
    val rejectRegex = "^[0-9.]+[0-9](-M[0-9]*|-RC.*|-beta.*|-alpha.*|-dev.*)$".toRegex(RegexOption.IGNORE_CASE)
    val excludedVersions = rootDir.resolve("../gradle/vcu-exclusions.txt")
        .readLines()
        .map { it.substringBefore('#').trim() }
        .toSet()
    versionSelector { versionCandidate ->
        !rejectRegex.matches(versionCandidate.candidate.version) &&
            versionCandidate.candidate.displayName !in excludedVersions
    }
}

dependencies {
    implementation(libs.org.jetbrains.kotlin.plugin.js.plain.objects)
    implementation(libs.org.jetbrains.kotlin.kotlin.gradle.plugin)
    implementation(libs.org.jmailen.gradle.kotlinter.gradle)
    implementation(libs.com.fasterxml.jackson.core.jackson.databind)
    implementation(libs.io.github.turansky.kfc.latest.tools)
    implementation(libs.nl.littlerobots.vcu.plugin)
    implementation(platform(libs.com.zegreatrob.testmints.testmints.bom))
    implementation("com.zegreatrob.testmints:mint-logs-plugin")
}

tasks {
    withType(FormatTask::class) {
        exclude { spec -> spec.file.absolutePath.contains("generated") }
    }
    withType(LintTask::class) {
        exclude { spec -> spec.file.absolutePath.contains("generated") }
    }
    clean {
        delete(rootProject.layout.buildDirectory)
        dependsOn(provider { (getTasksByName("clean", true) - this).toList() })
    }
}

