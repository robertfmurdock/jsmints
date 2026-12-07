import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsEnvSpec
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsPlugin

plugins {
    id("com.zegreatrob.jsmints.plugins.js-dependency-remediation")
    alias(rootLibs.plugins.com.zegreatrob.tools.dashboard.test.summary)
    alias(libs.plugins.io.github.gradle.nexus.publish.plugin)
    alias(libs.plugins.com.zegreatrob.tools.tagger)
    alias(libs.plugins.com.zegreatrob.tools.fingerprint)
    `maven-publish`
    signing
    id("com.zegreatrob.jsmints.plugins.versioning")
}

group = "com.zegreatrob.jsmints"

val nodeVersion = providers.fileContents(layout.projectDirectory.file("../.nvmrc")).asText.map { it.trim() }
val isCi = providers.environmentVariable("CI").isPresent

allprojects {
    tasks.matching { it.name == "kotlinNodeJsSetup" }.configureEach {
        doNotTrackState(
            "The Kotlin-managed Node.js distribution can contain unreadable files Gradle cannot snapshot."
        )
    }

    plugins.withType<NodeJsPlugin> {
        extensions.configure<NodeJsEnvSpec> {
            version.set(nodeVersion)
            if (isCi) {
                download.set(false)
            }
        }
    }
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

tagger {
    releaseBranch = "master"
    githubReleaseEnabled.set(true)
}

fingerprintConfig {
    includedProjects.set(
        listOf(
            "minjson",
            "minreact",
            "minreact-processor",
            "playwright",
            "react-data-loader",
            "react-testing-library",
            "user-event-testing-library",
            "wdio",
            "wdio-testing-library",
            "wdiorunner",
        )
    )
}

tasks {
    calculateVersion {
        enabled = false
    }
    register("collectResults") {
        dependsOn(provider { (getTasksByName("collectResults", true) - this).toList() })
    }
    register("formatKotlin") {
        dependsOn(provider { (getTasksByName("formatKotlin", true) - this).toList() })
    }
    check {
        dependsOn(provider { (getTasksByName("check", true) - this).toList() })
    }
    "versionCatalogUpdate" { dependsOn(":dependency-bom:ncuUpgrade") }
    release {
        mustRunAfter(check)
        finalizedBy(provider { (getTasksByName("publish", true)).toList() })
    }
    val closeAndReleaseSonatypeStagingRepository = named("closeAndReleaseSonatypeStagingRepository") {
        mustRunAfter(publish)
    }
    publish {
        mustRunAfter(check)
        dependsOn(provider { (getTasksByName("publish", true) - this).toList() })
        finalizedBy(closeAndReleaseSonatypeStagingRepository)
    }
}
