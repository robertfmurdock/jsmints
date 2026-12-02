import com.zegreatrob.jsmints.plugins.npmConstrained

plugins {
    id("com.zegreatrob.jsmints.plugins.publish")
    id("com.zegreatrob.jsmints.plugins.js")
}
kotlin.sourceSets.jsMain {
    dependencies {
        npmConstrained("@wdio/cli")
        npmConstrained("webdriverio")
    }
}

dependencies {
    jsMainImplementation(kotlin("stdlib"))
    jsMainImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-core")
    jsMainImplementation("io.github.oshai:kotlin-logging")
}
