import nl.littlerobots.vcu.plugin.versionSelector

plugins {
    alias(rootLibs.plugins.com.zegreatrob.tools.dashboard.test.summary)
    `maven-publish`
    alias(libs.plugins.io.github.gradle.nexus.publish.plugin)
    alias(libs.plugins.nl.littlerobots.version.catalog.update)
    alias(libs.plugins.com.zegreatrob.tools.fingerprint)
    base
    signing
}

nexusPublishing {
    this@nexusPublishing.repositories {
        sonatype {
            username.set(System.getenv("SONATYPE_USERNAME"))
            password.set(System.getenv("SONATYPE_PASSWORD"))
            nexusUrl.set(uri("https://ossrh-staging-api.central.sonatype.com/service/local/"))
            snapshotRepositoryUrl.set(uri("https://central.sonatype.com/repository/maven-snapshots/"))
            stagingProfileId.set("59331990bed4c")
        }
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

tasks {
    clean {
        delete(rootProject.layout.buildDirectory)
        dependsOn(provider { (getTasksByName("clean", true) - this).toList() })
    }
    check { dependsOn(provider { (getTasksByName("check", true) - this).toList() }) }
    assemble { dependsOn(provider { (getTasksByName("assemble", true) - this).toList() }) }
    register("formatKotlin") {
        description = "formatKotlinAggregate"
        dependsOn(provider { (getTasksByName("formatKotlin", true) - this).toList() })
    }
    register("collectResults") {
        description = "collectResultsAggregate"
        dependsOn(provider { (getTasksByName("collectResults", true) - this).toList() })
    }
    val closeAndReleaseSonatypeStagingRepository = named("closeAndReleaseSonatypeStagingRepository") {
        mustRunAfter(publish)
    }
    publish {
        mustRunAfter(check)
        dependsOn(provider { (getTasksByName("publish", true) - this).toList() })
        if (!isSnapshot()) {
            dependsOn(provider { (getTasksByName("publishPlugins", true) - this).toList() })
        }
        finalizedBy(closeAndReleaseSonatypeStagingRepository)
    }
}

fun Project.isSnapshot() = version.toString().contains("SNAPSHOT")
