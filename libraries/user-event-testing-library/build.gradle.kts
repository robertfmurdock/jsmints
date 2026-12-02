import com.zegreatrob.jsmints.plugins.npm

plugins {
    id("com.zegreatrob.jsmints.plugins.publish")
    id("com.zegreatrob.jsmints.plugins.jsdom-test")
}

kotlin.sourceSets.jsMain {
    dependencies {
        implementation(kotlin("stdlib"))
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core")

        npm("@testing-library/user-event")
        npm("@testing-library/dom")
    }
}

kotlin.sourceSets.jsTest {
    dependencies {
        implementation(project(":react-testing-library"))
        implementation("com.zegreatrob.testmints:async")
        implementation("com.zegreatrob.testmints:minassert")
        implementation("com.zegreatrob.testmints:standard")
        implementation("org.jetbrains.kotlin-wrappers:kotlin-react")
        implementation("org.jetbrains.kotlin-wrappers:kotlin-react-dom")
        implementation("org.jetbrains.kotlin:kotlin-test")
    }
}
