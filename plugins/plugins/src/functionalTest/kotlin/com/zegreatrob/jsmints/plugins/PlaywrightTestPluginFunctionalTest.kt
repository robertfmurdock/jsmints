package com.zegreatrob.jsmints.plugins

import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PlaywrightTestPluginFunctionalTest {
    @get:Rule
    val testProjectDir = TemporaryFolder()

    @Test
    fun `installer passes browser overrides and profiles to the CLI with configuration cache reuse`() {
        testProjectDir.newFile("settings.gradle.kts").writeText("rootProject.name = \"playwright-install\"")
        val command = testProjectDir.newFile("fake-node")
        command.writeText("#!/bin/sh\nprintf '%s\\n' \"$@\" > install-arguments.txt\n")
        command.setExecutable(true)
        testProjectDir.newFile("build.gradle.kts").writeText(
            """plugins { id("com.zegreatrob.jsmints.plugins.playwrighttest") }
                repositories { mavenCentral() }
                playwrightTest { profiles { register("chromium"); register("firefox") } }
                tasks.named<Exec>("installPlaywrightBrowser") {
                    executable = layout.projectDirectory.file("fake-node").asFile.absolutePath
                    args("--extra")
                }
            """.trimIndent(),
        )
        val arguments = testProjectDir.root.resolve("install-arguments.txt")
        val runner = GradleRunner.create().withProjectDir(testProjectDir.root).withPluginClasspath()
            .withArguments(
                "installPlaywrightBrowser", "-x", "kotlinNodeJsSetup", "-x", "kotlinNpmInstall",
                "-PplaywrightBrowser=webkit", "-PplaywrightInstallSystemDeps=true", "--configuration-cache", "--console=plain",
            )

        repeat(2) { attempt ->
            arguments.delete()
            val result = runner.build()
            if (attempt == 1) assertTrue(result.output, result.output.contains("Reusing configuration cache."))
            val actual = arguments.readLines()
            assertTrue(actual.first(), actual.first().endsWith("node_modules/playwright/cli.js"))
            assertEquals(listOf("install", "--with-deps", "webkit", "chromium", "firefox", "--extra"), actual.drop(1))
        }
    }

    @Test
    fun `runner passes configured values to the test process with configuration cache reuse`() {
        testProjectDir.newFile("settings.gradle.kts").writeText("rootProject.name = \"playwright-values\"")
        testProjectDir.newFile("build.gradle.kts").writeText(
            """plugins { id("com.zegreatrob.jsmints.plugins.playwrighttest") }
                repositories { mavenCentral() }
                playwrightTest {
                    baseUrl.set("https://configured.example")
                    timeoutMillis.set(12345)
                    profiles { register("smoke") { browser.set("firefox") } }
                }
            """.trimIndent(),
        )
        val source = testProjectDir.root.resolve("src/jsPlaywrightTest/kotlin/EnvironmentTest.kt")
        source.parentFile.mkdirs()
        source.writeText(
            """import kotlin.test.Test
                import kotlin.test.assertEquals
                class EnvironmentTest {
                    @Test fun values() {
                        assertEquals("firefox", js("process.env.JSMINTS_PLAYWRIGHT_BROWSER") as String)
                        assertEquals("smoke", js("process.env.JSMINTS_PLAYWRIGHT_PROFILE") as String)
                        assertEquals("false", js("process.env.JSMINTS_PLAYWRIGHT_HEADLESS") as String)
                        assertEquals("false", js("process.env.JSMINTS_PLAYWRIGHT_REUSE_BROWSER") as String)
                        assertEquals("https://override.example", js("process.env.BASEURL") as String)
                    }
                }
            """.trimIndent(),
        )
        val runner = GradleRunner.create().withProjectDir(testProjectDir.root).withPluginClasspath()
            .withArguments(
                "playwrightRun",
                "-x",
                "installPlaywrightBrowser",
                "-PplaywrightHeadless=false",
                "-PplaywrightReuseBrowser=false",
                "-PplaywrightBaseUrl=https://override.example",
                "--configuration-cache",
                "--console=plain",
            )

        repeat(2) { attempt ->
            val result = runner.build()
            if (attempt == 1) assertTrue(result.output, result.output.contains("Reusing configuration cache."))
        }
    }

    @Test
    fun `configured timeout limits a pending test`() {
        testProjectDir.newFile("settings.gradle.kts").writeText("rootProject.name = \"playwright-timeout\"")
        testProjectDir.newFile("build.gradle.kts").writeText(
            """plugins { id("com.zegreatrob.jsmints.plugins.playwrighttest") }
                repositories { mavenCentral() }
                playwrightTest { timeoutMillis.set(50) }
            """.trimIndent(),
        )
        val source = testProjectDir.root.resolve("src/jsPlaywrightTest/kotlin/TimeoutTest.kt")
        source.parentFile.mkdirs()
        source.writeText(
            """import kotlin.test.Test
                import kotlin.js.Promise
                class TimeoutTest {
                    @Test fun pending(): Promise<Unit> = js("new Promise(resolve => setTimeout(resolve, 500))")
                }
            """.trimIndent(),
        )

        GradleRunner.create().withProjectDir(testProjectDir.root).withPluginClasspath()
            .withArguments("playwrightRun", "-x", "installPlaywrightBrowser", "--configuration-cache", "--console=plain")
            .buildAndFail()
        val report = testProjectDir.root.resolve("build/test-results/jsNodePlaywrightTest")
            .walkTopDown().filter { it.extension == "xml" }.joinToString("\n") { it.readText() }
        assertTrue(report, report.contains("Timeout of 50ms exceeded"))
    }

    @Test
    fun `runner reads browser after task execution starts`() {
        testProjectDir.newFile("settings.gradle.kts").writeText("rootProject.name = \"playwright-lazy\"")
        testProjectDir.newFile("build.gradle.kts").writeText(
            """plugins { id("com.zegreatrob.jsmints.plugins.playwrighttest") }
                repositories { mavenCentral() }
                val marker = layout.projectDirectory.file("execution-started").asFile
                playwrightTest {
                    profiles {
                        register("smoke") {
                            browser.set(providers.provider {
                                check(marker.isFile) { "Browser was read before task execution" }
                                "firefox"
                            })
                        }
                    }
                }
                tasks.named("jsNodePlaywrightSmokeTest") { doFirst { marker.writeText("started") } }
            """.trimIndent(),
        )
        val source = testProjectDir.root.resolve("src/jsPlaywrightTest/kotlin/EnvironmentTest.kt")
        source.parentFile.mkdirs()
        source.writeText(
            """import kotlin.test.Test
                import kotlin.test.assertEquals
                class EnvironmentTest {
                    @Test fun browser() {
                        assertEquals("firefox", js("process.env.JSMINTS_PLAYWRIGHT_BROWSER") as String)
                    }
                }
            """.trimIndent(),
        )

        GradleRunner.create().withProjectDir(testProjectDir.root).withPluginClasspath()
            .withArguments("playwrightRun", "-x", "installPlaywrightBrowser", "--no-configuration-cache", "--console=plain")
            .build()
    }

    @Test
    fun `bare test name selects scenarios in each profile with configuration cache reuse`() {
        selectionFixture(profiles = true)
        repeat(2) { attempt ->
            val result = selectionRunner("selectedScenario").build()
            if (attempt == 1) assertTrue(result.output, result.output.contains("Reusing configuration cache."))
            assertSelected("jsNodePlaywrightChromiumTest")
            assertSelected("jsNodePlaywrightFirefoxTest")
        }
    }

    @Test
    fun `qualified wildcard selects a scenario in the default runner`() {
        selectionFixture()

        selectionRunner("*SelectionTest.selected*").build()

        assertSelected("jsNodePlaywrightTest")
    }

    @Test
    fun `missing test name fails with a useful message`() {
        selectionFixture()

        val result = selectionRunner("missingScenario").buildAndFail()

        assertTrue(result.output, result.output.contains("missingScenario"))
        assertTrue(result.output, result.output.contains("No tests found"))
    }

    private fun selectionFixture(profiles: Boolean = false) {
        testProjectDir.newFile("settings.gradle.kts").writeText("rootProject.name = \"playwright-filter\"")
        testProjectDir.newFile("build.gradle.kts").writeText(
            """plugins { id("com.zegreatrob.jsmints.plugins.playwrighttest") }
                repositories { mavenCentral() }
                ${if (profiles) "playwrightTest { profiles { register(\"chromium\"); register(\"firefox\") } }" else ""}
            """.trimIndent(),
        )
        val source = testProjectDir.root.resolve("src/jsPlaywrightTest/kotlin/SelectionTest.kt")
        source.parentFile.mkdirs()
        source.writeText(
            """import kotlin.test.Test
                class SelectionTest {
                    @Test fun selectedScenario() { }
                    @Test fun otherScenario() { error("unexpected scenario") }
                }
            """.trimIndent(),
        )
    }

    private fun selectionRunner(filter: String) = GradleRunner.create().withProjectDir(testProjectDir.root).withPluginClasspath()
        .withArguments("playwrightRun", "--tests", filter, "-x", "installPlaywrightBrowser", "--configuration-cache", "--console=plain")

    private fun assertSelected(task: String) {
        val report = testProjectDir.root.resolve("build/test-results/$task")
            .walkTopDown().filter { it.extension == "xml" }.joinToString("\n") { it.readText() }
        assertTrue(report, report.contains("selectedScenario"))
        assertFalse(report, report.contains("otherScenario"))
    }

    @Test
    fun `check schedules Playwright for a project applying only its plugin`() {
        testProjectDir.newFile("settings.gradle.kts").writeText("rootProject.name = \"playwright-consumer\"")
        testProjectDir.newFile("build.gradle.kts").writeText(
            """
            plugins {
                id("com.zegreatrob.jsmints.plugins.playwrighttest")
            }

            repositories {
                mavenCentral()
            }
            """.trimIndent(),
        )

        val result = GradleRunner.create()
            .withProjectDir(testProjectDir.root)
            .withPluginClasspath()
            .withArguments("check", "--dry-run", "--configuration-cache")
            .build()

        assertTrue(result.output, result.output.contains(":installPlaywrightBrowser SKIPPED"))
        assertTrue(result.output, result.output.contains(":jsNodePlaywrightTest SKIPPED"))
        assertTrue(result.output, result.output.contains(":playwrightRun SKIPPED"))
        assertFalse(result.output, result.output.contains(":showPlaywrightTrace"))
    }

    @Test
    fun `viewer selects the latest trace or the requested archive`() {
        testProjectDir.newFile("settings.gradle.kts").writeText("rootProject.name = \"playwright-consumer\"")
        val command = testProjectDir.newFile("fake-node")
        command.writeText("#!/bin/sh\nprintf '%s\\n' \"$@\" > viewer-arguments.txt\n")
        command.setExecutable(true)
        testProjectDir.newFile("build.gradle.kts").writeText(
            """
            import com.zegreatrob.jsmints.plugins.ShowPlaywrightTrace
            plugins { id("com.zegreatrob.jsmints.plugins.playwrighttest") }
            repositories { mavenCentral() }
            tasks.named<ShowPlaywrightTrace>("showPlaywrightTrace") {
                nodeExecutable.set(layout.projectDirectory.file("fake-node").asFile.absolutePath)
            }
            """.trimIndent(),
        )
        val traces = testProjectDir.root.resolve("build/reports/playwright/traces")
        val older = traces.resolve("older.zip").apply {
            parentFile.mkdirs()
            writeText("old")
            setLastModified(1_000)
        }
        val latest = traces.resolve("firefox/latest trace.zip").apply {
            parentFile.mkdirs()
            writeText("new")
            setLastModified(2_000)
        }
        val arguments = testProjectDir.root.resolve("viewer-arguments.txt")
        fun run(vararg args: String) = GradleRunner.create().withProjectDir(testProjectDir.root).withPluginClasspath()
            .withArguments(listOf("showPlaywrightTrace", "-x", "kotlinNodeJsSetup", "-x", "kotlinNpmInstall", "--configuration-cache") + args)
            .build()

        run()
        val latestArguments = arguments.readLines()
        assertTrue(latestArguments.first(), latestArguments.first().endsWith("node_modules/playwright/cli.js"))
        assertEquals("show-trace", latestArguments[1])
        assertEquals(latest.canonicalFile, File(latestArguments[2]).canonicalFile)
        run("--trace=${older.absolutePath}")
        assertEquals("show-trace", arguments.readLines()[1])
        assertEquals(older.canonicalFile, File(arguments.readLines()[2]).canonicalFile)
    }

    @Test
    fun `viewer reports the directory when no trace exists`() {
        testProjectDir.newFile("settings.gradle.kts").writeText("rootProject.name = \"playwright-consumer\"")
        testProjectDir.newFile("build.gradle.kts").writeText(
            """plugins { id("com.zegreatrob.jsmints.plugins.playwrighttest") }
                repositories { mavenCentral() }
            """.trimIndent(),
        )
        val result = GradleRunner.create().withProjectDir(testProjectDir.root).withPluginClasspath()
            .withArguments("showPlaywrightTrace", "-x", "kotlinNodeJsSetup", "-x", "kotlinNpmInstall")
            .buildAndFail()
        assertTrue(result.output, result.output.contains(testProjectDir.root.resolve("build/reports/playwright/traces").absolutePath))
        assertTrue(result.output, result.output.contains("No Playwright traces"))
    }

    @Test
    fun `trace diagnostics appear for failed tests and stay quiet for passing tests`() {
        testProjectDir.newFile("settings.gradle.kts").writeText("rootProject.name = \"trace-output\"")
        testProjectDir.newFile("build.gradle.kts").writeText(
            """
            import com.zegreatrob.jsmints.plugins.PlaywrightTraceDiagnostics
            plugins {
                java
                id("com.zegreatrob.jsmints.plugins.playwrighttest")
            }
            repositories { mavenCentral() }
            dependencies { testImplementation("junit:junit:4.13.2") }
            tasks.test {
                val diagnostics = PlaywrightTraceDiagnostics()
                addTestOutputListener(diagnostics)
                addTestListener(diagnostics)
            }
            """.trimIndent(),
        )
        val source = testProjectDir.root.resolve("src/test/java/TraceOutputTest.java")
        source.parentFile.mkdirs()
        source.writeText(
            """
            import org.junit.Test;
            public class TraceOutputTest {
                @Test public void passes() {
                    System.out.println("Playwright trace: passing.zip");
                    System.out.println("Open it with: passing command");
                    System.out.println("Or directly: passing direct command");
                    System.out.println("unrelated passing output");
                }
                @Test public void fails() {
                    System.out.println("unrelated failing output");
                    System.out.println("Playwright trace: failing.zip");
                    System.out.println("Open it with: failing command");
                    System.out.println("Or directly: failing direct command");
                    throw new AssertionError("original test failure");
                }
            }
            """.trimIndent(),
        )
        fun runner() = GradleRunner.create().withProjectDir(testProjectDir.root).withPluginClasspath()
            .withArguments("test", "--configuration-cache", "--console=plain")

        repeat(2) { attempt ->
            val result = runner().buildAndFail()
            assertTrue(result.output, result.output.contains("Playwright trace: failing.zip"))
            assertTrue(result.output, result.output.contains("Open it with: failing command"))
            assertTrue(result.output, result.output.contains("Or directly: failing direct command"))
            assertFalse(result.output, result.output.contains("passing.zip"))
            assertFalse(result.output, result.output.contains("passing direct command"))
            assertFalse(result.output, result.output.contains("unrelated failing output"))
            assertFalse(result.output, result.output.contains("unrelated passing output"))
            if (attempt == 1) assertTrue(result.output, result.output.contains("Reusing configuration cache."))
        }
    }
}
