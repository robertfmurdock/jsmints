import com.zegreatrob.jsmints.plugins.npm

plugins {
    id("com.zegreatrob.jsmints.plugins.publish")
    id("com.zegreatrob.jsmints.plugins.js")
    id("com.zegreatrob.jsmints.plugins.playwrighttest")
}

group = "com.zegreatrob.jsmints"

playwrightTest {
    profiles {
        register("chromium")
        register("firefox")
    }
}

kotlin.sourceSets.jsMain {
    dependencies {
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core")
        api("org.jetbrains.kotlinx:kotlinx-coroutines-test")
        api("com.zegreatrob.testmints:async")

        npm("playwright")
    }
}

val sharedFixture = layout.projectDirectory.dir(
    "../../browser-testing-fixture/src/jsE2eTest/resources/com/zegreatrob/wrapper/wdio/testing/library",
)

kotlin.sourceSets.named("jsPlaywrightTest") {
    resources.srcDir(sharedFixture)
    dependencies {
        implementation("org.jetbrains.kotlin-wrappers:kotlin-node")
        npm("jszip")
    }
}
