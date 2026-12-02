import com.zegreatrob.jsmints.plugins.npmConstrained

import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsBinaryMode

plugins {
    id("com.zegreatrob.jsmints.plugins.publish")
    id("com.zegreatrob.jsmints.plugins.js")
}

kotlin {
    js {
        nodejs {
            useCommonJs()
        }
    }
}

kotlin.sourceSets.jsMain {
    dependencies {
        npmConstrained("@wdio/cli")
        npmConstrained("@wdio/dot-reporter")
        npmConstrained("@wdio/junit-reporter")
        npmConstrained("@wdio/local-runner")
        npmConstrained("@wdio/mocha-framework")
    }
}

dependencies {
    jsMainImplementation(kotlin("stdlib"))
    jsMainImplementation(platform(libs.org.jetbrains.kotlin.kotlin.bom))
    jsMainImplementation(platform(libs.org.jetbrains.kotlinx.kotlinx.coroutines.bom))
    jsMainImplementation(platform(libs.org.jetbrains.kotlin.wrappers.kotlin.wrappers.bom))
    jsMainImplementation(libs.io.github.oshai.kotlin.logging)
    jsMainImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-core")
    jsMainImplementation("org.jetbrains.kotlin-wrappers:kotlin-js")
    jsMainImplementation("org.jetbrains.kotlin-wrappers:kotlin-node")
}

val executable = configurations.create("executable") {
    isCanBeResolved = false
    isCanBeConsumed = true
    attributes { attribute(Attribute.of("com.zegreatrob.executable", String::class.java), "runner") }
}

val productionBinary = kotlin.js().binaries.executable()
    .single { it.mode == KotlinJsBinaryMode.PRODUCTION }

tasks {
    val executableJar = register<Jar>("executableJar") {
        archiveClassifier.set("executable")
        from(productionBinary.linkTask.flatMap { it.destinationDirectory })
    }

    artifacts.add(executable.name, executableJar) { builtBy(executableJar) }
    publishing.publications {
        withType<MavenPublication>().all {
            val publicationName = name
            val publicationExecutable = register<Jar>("${publicationName}ExecutableJar") {
                archiveClassifier.set("executable")
                destinationDirectory.set(layout.buildDirectory.dir("publication-executable/$publicationName"))
                from(productionBinary.linkTask.flatMap { it.destinationDirectory })
            }
            artifact(publicationExecutable)
        }
    }
}
