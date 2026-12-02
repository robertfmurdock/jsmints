import com.zegreatrob.jsmints.plugins.npm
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
        implementation(kotlin("stdlib"))
        implementation(project.dependencies.platform(libs.org.jetbrains.kotlin.kotlin.bom))
        implementation(project.dependencies.platform(libs.org.jetbrains.kotlinx.kotlinx.coroutines.bom))
        implementation(project.dependencies.platform(libs.org.jetbrains.kotlin.wrappers.kotlin.wrappers.bom))
        implementation(libs.io.github.oshai.kotlin.logging)
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core")
        implementation("org.jetbrains.kotlin-wrappers:kotlin-js")
        implementation("org.jetbrains.kotlin-wrappers:kotlin-node")

        npm("@wdio/cli")
        npm("@wdio/dot-reporter")
        npm("@wdio/junit-reporter")
        npm("@wdio/local-runner")
        npm("@wdio/mocha-framework")
    }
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
