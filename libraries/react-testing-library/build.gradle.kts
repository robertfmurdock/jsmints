import com.zegreatrob.jsmints.plugins.npm

plugins {
    id("com.zegreatrob.jsmints.plugins.generated-source-lint")
    id("com.zegreatrob.jsmints.plugins.wrapper")
    id("com.zegreatrob.jsmints.plugins.publish")
    id("com.zegreatrob.jsmints.plugins.jsdom-test")
}

wrapper {
    includedBuild.set(true)
}

kotlin.sourceSets.jsMain {
    dependencies {
        implementation(kotlin("stdlib"))
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core")
        implementation("org.jetbrains.kotlin-wrappers:kotlin-react")

        npm("@testing-library/react")
    }
}

kotlin.sourceSets.jsTest {
    dependencies {
        implementation("com.zegreatrob.testmints:async")
        implementation("com.zegreatrob.testmints:minassert")
        implementation("com.zegreatrob.testmints:standard")
        implementation("org.jetbrains.kotlin-wrappers:kotlin-react-dom")
        implementation("org.jetbrains.kotlin:kotlin-test")
    }
}
