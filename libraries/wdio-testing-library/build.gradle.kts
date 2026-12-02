import com.zegreatrob.jsmints.plugins.npm

plugins {
    id("com.zegreatrob.jsmints.plugins.generated-source-lint")
    id("com.zegreatrob.jsmints.plugins.wrapper")
    id("com.zegreatrob.jsmints.plugins.publish")
    id("com.zegreatrob.jsmints.plugins.js")
}

wrapper {
    includedBuild.set(true)
}

kotlin.sourceSets.jsMain {
    dependencies {
        api(project(":wdio"))
        implementation(kotlin("stdlib"))
        implementation("io.github.oshai:kotlin-logging")
        implementation("org.jetbrains.kotlin-wrappers:kotlin-js")
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core")

        npm("@sventschui/webdriverio-testing-library")
    }
}

tasks {
    named("jsNodeTest") {
        enabled = false
    }
    named("jsTestTestDevelopmentExecutableCompileSync") {
        enabled = false
    }
}
