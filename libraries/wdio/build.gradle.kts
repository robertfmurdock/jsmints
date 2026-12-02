import com.zegreatrob.jsmints.plugins.npm

plugins {
    id("com.zegreatrob.jsmints.plugins.publish")
    id("com.zegreatrob.jsmints.plugins.js")
}

kotlin.sourceSets.jsMain {
    dependencies {
        implementation(kotlin("stdlib"))
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core")
        implementation("io.github.oshai:kotlin-logging")

        npm("@wdio/cli")
        npm("webdriverio")
    }
}
