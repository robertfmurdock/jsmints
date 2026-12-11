package com.zegreatrob.jsmints.plugins

import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsBinaryMode
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsPlugin
import org.jetbrains.kotlin.gradle.targets.js.npm.npmProject
import org.jetbrains.kotlin.gradle.targets.js.testing.KotlinJsTest
import org.jetbrains.kotlin.gradle.targets.js.testing.mocha.KotlinMocha

plugins {
    kotlin("multiplatform")
}

val target = kotlin.js()
target.nodejs()
val compilation = target.compilations.create("playwrightTest") {
    associateWith(target.compilations.getByName("main"))
    defaultSourceSet.dependencies {
        implementation(kotlin("test"))
    }
}

val binary = target.binaries.executable(compilation).single { it.mode == KotlinJsBinaryMode.DEVELOPMENT }

val playwrightTest = extensions.create<PlaywrightTestExtension>("playwrightTest")
playwrightTest.browser.convention("chromium")
playwrightTest.headless.convention(true)
playwrightTest.reuseBrowser.convention(true)
playwrightTest.timeoutMillis.convention(60_000)
playwrightTest.configDirectory.convention(layout.projectDirectory.dir("playwright.conf.d"))
val browserOverride = providers.gradleProperty("playwrightBrowser")
val selectedProfile = providers.gradleProperty("playwrightProfile")
val baseUrlOverride = providers.gradleProperty("playwrightBaseUrl")
val headlessOverride = providers.gradleProperty("playwrightHeadless").map(String::toBooleanStrict)
val reuseOverride = providers.gradleProperty("playwrightReuseBrowser").map(String::toBooleanStrict)
val installSystemDependencies = providers.gradleProperty("playwrightInstallSystemDeps").map(String::toBooleanStrict).orElse(false)
val node = NodeJsPlugin.apply(rootProject)
val npmProject = compilation.npmProject
val tracesDirectory = layout.buildDirectory.dir("reports/playwright/traces")
val installBrowser = tasks.register<InstallPlaywrightBrowser>("installPlaywrightBrowser") {
    group = "verification"
    description = "Installs the browser required by the locked Playwright package."
    dependsOn(":kotlinNodeJsSetup", ":kotlinNpmInstall")
    nodeExecutable.set(node.executable)
    cliPath.set(npmProject.nodeModulesDir.map { it.file("playwright/cli.js").asFile.absolutePath })
    systemDependencies.set(installSystemDependencies)
    engines.add(browserOverride.orElse(playwrightTest.browser))
}

tasks.register<ShowPlaywrightTrace>("showPlaywrightTrace") {
    group = "verification"
    description = "Opens a Playwright trace in the viewer."
    dependsOn(":kotlinNodeJsSetup", ":kotlinNpmInstall")
    traceDirectory.set(tracesDirectory)
    projectDirectory.set(layout.projectDirectory)
    nodeExecutable.set(node.executable)
    playwrightCli.set(npmProject.nodeModulesDir.map { it.file("playwright/cli.js") })
}
val showTraceTaskPath = "${if (project.path == ":") "" else project.path}:showPlaywrightTrace"
fun shellQuote(value: String) = "'" + value.replace("'", "'\\''") + "'"
val showTraceCommand = "./gradlew -p ${shellQuote(rootProject.projectDir.absolutePath)} ${shellQuote(showTraceTaskPath)}"

fun KotlinJsTest.configurePlaywrightRun(profile: PlaywrightProfile?) {
    val suiteTimeout = profile?.timeoutMillis?.orElse(playwrightTest.timeoutMillis) ?: playwrightTest.timeoutMillis
    useMocha()
    val traceDiagnostics = PlaywrightTraceDiagnostics()
    addTestOutputListener(traceDiagnostics)
    addTestListener(traceDiagnostics)
    dependsOn(installBrowser, binary.linkSyncTask)
    inputFileProperty.set(binary.mainFileSyncPath)

    val profileName = profile?.name
    val engine = profile?.browser ?: browserOverride.orElse(playwrightTest.browser)
    val tracePath = profileName?.let { tracesDirectory.map { directory -> directory.dir(it) } } ?: tracesDirectory
    val configuration = playwrightTest.configDirectory
    inputs.files(configuration.map { it.asFileTree }).withPathSensitivity(PathSensitivity.RELATIVE)
    environment("JSMINTS_PLAYWRIGHT_SHOW_TRACE_COMMAND", showTraceCommand)
    val playwrightCli = npmProject.nodeModulesDir.map { it.file("playwright/cli.js").asFile.absolutePath }
    val resources = binary.mainFileSyncPath.map { it.asFile.parent }
    val baseUrl = baseUrlOverride.orElse(profile?.baseUrl?.orElse(playwrightTest.baseUrl) ?: playwrightTest.baseUrl)
    val headless = headlessOverride.orElse(profile?.headless?.orElse(playwrightTest.headless) ?: playwrightTest.headless)
    val reuse = reuseOverride.orElse(profile?.reuseBrowser?.orElse(playwrightTest.reuseBrowser) ?: playwrightTest.reuseBrowser)
    doFirst {
        val task = this as KotlinJsTest
        val timeout = suiteTimeout.get()
        require(timeout > 0) { "Playwright test timeout must be positive" }
        (task.testFramework as KotlinMocha).timeout = timeout.toString()
        val browser = engine.get()
        require(browser in listOf("chromium", "firefox", "webkit")) { "Unsupported Playwright browser: $browser" }
        task.environment("JSMINTS_PLAYWRIGHT_CLI", playwrightCli.get())
        task.environment("JSMINTS_PLAYWRIGHT_CONFIG_DIRECTORY", configuration.get().asFile.absolutePath)
        task.environment("JSMINTS_PLAYWRIGHT_PROFILE", profileName ?: browser)
        task.environment("JSMINTS_PLAYWRIGHT_TRACE_DIRECTORY", tracePath.get().asFile.absolutePath)
        task.environment("JSMINTS_PLAYWRIGHT_RESOURCES", resources.get())
        baseUrl.orNull?.let { task.environment("BASEURL", it) }
        task.environment("JSMINTS_PLAYWRIGHT_BROWSER", browser)
        task.environment("JSMINTS_PLAYWRIGHT_HEADLESS", headless.get().toString())
        task.environment("JSMINTS_PLAYWRIGHT_REUSE_BROWSER", reuse.get().toString())
    }
    doNotTrackState("Always exercise Playwright against the installed browser.")
}

target.nodejs {
    val defaultRun = testRuns.create("playwright") {
        setExecutionSourceFrom(compilation)
        executionTask.configure { configurePlaywrightRun(null) }
    }
    val runs = mutableMapOf<String, TaskProvider<KotlinJsTest>>()
    playwrightTest.profiles.all {
        val profile = this
        require(name.matches(Regex("[a-z][a-z0-9]*"))) { "Invalid Playwright profile name: $name" }
        browser.convention(name)
        installBrowser.configure { engines.add(profile.browser) }
        val browserRun = testRuns.create("playwright${name.replaceFirstChar(Char::uppercaseChar)}") {
            setExecutionSourceFrom(compilation)
            executionTask.configure { configurePlaywrightRun(profile) }
        }
        runs[name] = browserRun.executionTask
    }

    val run = tasks.register<PlaywrightRun>("playwrightRun") {
        group = "verification"
        description = "Runs the configured Kotlin/JS Playwright browser profiles."
        applyFilter = { pattern ->
            val matcher = if ('*' in pattern || '.' in pattern) pattern else "*$pattern*"
            (runs.values + defaultRun.executionTask).forEach { task ->
                task.configure {
                    filter.includeTestsMatching(matcher)
                    filter.isFailOnNoMatchingTests = true
                }
            }
        }
        dependsOn(
            provider {
                val selection = selectedProfile.orNull
                require(selection == null || !browserOverride.isPresent) {
                    "Choose either playwrightProfile or playwrightBrowser"
                }
                when {
                    selection != null -> listOf(requireNotNull(runs[selection]) { "Unknown Playwright profile: $selection" })
                    browserOverride.isPresent || runs.isEmpty() -> listOf(defaultRun.executionTask)
                    else -> runs.values.toList()
                }
            },
        )
    }
    tasks.named("check") {
        dependsOn(run)
    }
}
