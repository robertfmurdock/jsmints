import org.apache.tools.ant.filters.ReplaceTokens
import org.jetbrains.kotlin.com.google.gson.JsonElement
import org.jmailen.gradle.kotlinter.tasks.FormatTask
import org.jmailen.gradle.kotlinter.tasks.LintTask
import java.nio.charset.Charset
import java.util.*

plugins {
    `java-gradle-plugin`
    `kotlin-dsl`
    alias(libs.plugins.com.gradle.plugin.publish)
    alias(libs.plugins.org.jmailen.kotlinter)
    id("org.jetbrains.kotlin.jvm") version (embeddedKotlinVersion)
    signing
}

// The standalone plugin build also resolves Kotlin's publication helper classpath.
configurations.matching { it.name == "kotlinBouncyCastleConfiguration" }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.bouncycastle" && requested.version == "1.84") {
            useVersion("1.87")
        }
    }
}

dependencies {
    // Keep the runtime stdlib aligned with the Kotlin compiler used for this plugin.
    implementation(kotlin("stdlib"))
    implementation(gradleApi())
    implementation(libs.com.fasterxml.jackson.core.jackson.databind)
    implementation(libs.com.google.devtools.ksp)
    implementation(libs.org.jetbrains.kotlin.kotlin.gradle.plugin)

    testImplementation(libs.junit)
}
gradlePlugin {
    website.set("https://github.com/robertfmurdock/jsmints")
    vcsUrl.set("https://github.com/robertfmurdock/jsmints")
    plugins {
        named("com.zegreatrob.jsmints.plugins.jspackage") {
            displayName = "Jsmints Js Package Plugin"
            description =
                "This plugin will load Javascript dependencies from a package.json file and apply them to a Kotlin JS gradle project."
            tags.addAll("javascript", "js", "package.json", "jsmints", "kotlin")
        }
        named("com.zegreatrob.jsmints.plugins.minreact") {
            displayName = "Jsmints Minreact Plugin"
            description =
                "This plugin will generate boilerplate related to working with React in Kotlin for function components and their props."
            tags.addAll("javascript", "js", "react", "minreact", "jsmints", "kotlin")
        }
        named("com.zegreatrob.jsmints.plugins.wrapper") {
            displayName = "Jsmints Wrapper Plugin"
            description =
                "This plugin will generate boilerplate for external types."
            tags.addAll("javascript", "js", "typescript", "jsmints", "kotlin")
        }
        named("com.zegreatrob.jsmints.plugins.ncu") {
            displayName = "Jsmints NCU Plugin"
            description =
                "This plugin provides tasks for using the npm-check-updates npm program, for updating package.json dependencies when using Kotlin JS."
            tags.addAll("javascript", "js", "package.json", "jsmints", "kotlin", "ncu", "npm-check-updates")
        }
        named("com.zegreatrob.jsmints.plugins.playwrighttest") {
            displayName = "Jsmints Playwright Test Plugin"
            description = "Runs Kotlin/JS tests in Node with Playwright browser profiles."
            tags.addAll("javascript", "js", "jsmints", "kotlin", "playwright", "testing")
        }
        named("com.zegreatrob.jsmints.plugins.wdiotest") {
            displayName = "Jsmints WDIO Test Plugin"
            description =
                "This plugin adds support for using wdio.js with Kotlin JS, with some configuration conveniences."
            tags.addAll("javascript", "js", "wdio.js", "jsmints", "kotlin", "wdio", "webdriver")
        }
    }
}

testing {
    suites {
        register("functionalTest", JvmTestSuite::class) {
            useJUnit()
            gradlePlugin.testSourceSets(sources)
        }
    }
}

dependencies {
    add("functionalTestImplementation", gradleTestKit())
    add("functionalTestImplementation", libs.junit)
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
        freeCompilerArgs.add("-Xname-based-destructuring=name-mismatch")
    }
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

tasks {
    check { dependsOn(named("functionalTest")) }
    pluginUnderTestMetadata {
        // TestKit fingerprints this classpath; a jar avoids racing on loose class files in build/classes.
        pluginClasspath.setFrom(jar, configurations.runtimeClasspath)
    }
    withType<FormatTask> {
        exclude { spec -> spec.file.absolutePath.contains("generated-sources") }
    }
    withType<LintTask> {
        exclude { spec -> spec.file.absolutePath.contains("generated-sources") }
    }
    val copyTemplates = register<Copy>("copyTemplates") {
        inputs.property("version", rootProject.version)
        filteringCharset = "UTF-8"

        val packageFile = rootProject.layout.projectDirectory.file("../libraries/dependency-bom/package.json")
        val packageContents = providers.fileContents(packageFile).asText
        val bomVersion = rootProject.version.toString()
        inputs.file(packageFile)
        val templateTokens = packageContents.map { contents ->
            val gson = org.jetbrains.kotlin.com.google.gson.GsonBuilder()
                .setPrettyPrinting()
                .disableHtmlEscaping()
                .serializeNulls()
                .create()
            val packageJson = gson.fromJson(contents, JsonElement::class.java)
            // Local so the lambda captures no script instance, which the configuration cache rejects.
            fun JsonElement.dependency(name: String) = asJsonObject.getAsJsonObject("dependencies")
                .getAsJsonPrimitive(name)
                .asString
            mapOf(
                "JSMINTS_BOM_VERSION" to bomVersion,
                "NCU_VERSION" to packageJson.dependency("npm-check-updates"),
                "WDIO_NICE_HTML_REPORTER_VERSION" to packageJson.dependency("wdio-html-nice-reporter"),
                "WDIO_TIMELINE_REPORTER_VERSION" to packageJson.dependency("wdio-timeline-reporter"),
                "WDIO_ALLURE_REPORTER_VERSION" to packageJson.dependency("@wdio/allure-reporter"),
                "ALLURE_CLI_VERSION" to packageJson.dependency("allure-commandline"),
            )
        }

        from(project.projectDir.resolve("src/main/templates")) {
            eachFile {
                filter<ReplaceTokens>("tokens" to templateTokens.get())
            }
        }
        into(project.layout.buildDirectory.dir("generated-sources/templates/kotlin/main"))
    }
    compileKotlin {
        dependsOn(copyTemplates)
    }
    val projectResultPath = rootProject.layout.buildDirectory
        .dir("test-output/${project.path}/results".replace(":", "/"))
    register<Copy>("collectResults") {
        group = "verification"
        description = "Collects this project's reports and test results."
        mustRunAfter(check)
        from(layout.buildDirectory.dir("reports"))
        from(layout.buildDirectory.dir("test-results"))
        into(projectResultPath)
    }


    sourceSets {
        main {
            java.srcDirs(copyTemplates)
        }
    }
}

signing {
    val signingKey = project.findProperty("signingKey") as String?
    val signingPassword = project.findProperty("signingPassword") as String?

    if (signingKey != null) {
        val decodedKey = Base64.getDecoder().decode(signingKey).toString(Charset.defaultCharset())
        useInMemoryPgpKeys(
            decodedKey,
            signingPassword
        )
    }
    sign(publishing.publications)
}

group = "com.zegreatrob.jsmints"

val scmUrl = "https://github.com/robertfmurdock/jsmints"

publishing.publications.withType<MavenPublication>().configureEach {
    pom.name.set(project.name)
    pom.description.set(project.name)
    pom.url.set(scmUrl)

    pom.licenses {
        license {
            name.set("MIT License")
            url.set(scmUrl)
            distribution.set("repo")
        }
    }
    pom.developers {
        developer {
            id.set("robertfmurdock")
            name.set("Rob Murdock")
            email.set("rob@continuousexcellence.io")
        }
    }
    pom.scm {
        url.set(scmUrl)
        connection.set("git@github.com:robertfmurdock/jsmints.git")
        developerConnection.set("git@github.com:robertfmurdock/jsmints.git")
    }
}
