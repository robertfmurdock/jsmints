package com.zegreatrob.wrapper.playwright

import com.zegreatrob.testmints.async.asyncSetup
import com.zegreatrob.testmints.async.asyncTestTemplate
import kotlinx.coroutines.await
import node.buffer.BufferEncoding
import node.buffer.utf8
import node.fs.RmOptions
import node.fs.existsSync
import node.fs.mkdtempSync
import node.fs.readFileSync
import node.fs.rmSync
import node.os.tmpdir
import node.path.path
import node.process.process
import kotlin.js.JsModule
import kotlin.js.Json
import kotlin.js.Promise
import kotlin.js.json
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class PlaywrightRunnerTest {
    @Test
    fun loadsPackagedResourcesFromTheNodeRunner() = asyncSetup(object {
        val directory = requireNotNull(process.env["JSMINTS_PLAYWRIGHT_RESOURCES"])
    }) exercise {
        readFileSync(path.join(directory, "cool-file.txt"), BufferEncoding.utf8)
    } verify { contents ->
        assertEquals("Cool File Content", contents)
    }

    @Test
    fun nodeRunnerCanReachAPublicHttpsEndpoint() = asyncSetup(object {
        val endpoint = "https://example.com"
        val fetch: (String) -> Promise<FetchResponse> =
            js("(url) => fetch(url, { signal: AbortSignal.timeout(4000) })")
    }) exercise {
        fetch(endpoint).await().status
    } verify { status ->
        assertEquals(200, status)
    }

    private val traceSetup = asyncTestTemplate(
        sharedSetup = { mkdtempSync(path.join(tmpdir(), "jsmints-playwright-")) },
        sharedTeardown = { directory: String ->
            rmSync(directory, RmOptions(recursive = true, force = true))
        },
    )

    @Test
    fun exerciseFailureRetainsATraceAndClosesThePage() = failingScenario { setup, failure ->
        setup exercise { throw failure } verify {}
    }

    @Test
    fun verificationFailureRetainsATraceAndClosesThePage() = failingScenario { setup, failure ->
        setup exercise { url } verify { throw failure }
    }

    @Test
    fun delayedTraceRetainsOnlyTheRecordingAndTheNextScenarioGetsAFreshContext() = traceSetup.with({ directory ->
        object {
            val tracePath = path.join(directory, "delayed.zip")
            val failure = IllegalStateException("recorded step failed")
            val setupUrl = "about:blank#synthetic-setup"
            val recordedUrl = "about:blank#recorded-step"
        }
    }) exercise {
        lateinit var openedPage: Page
        val scenario = playwrightSetupFrom(
            run = { scenario ->
                playwrightTest(startTracingAutomatically = false, failureTracePath = tracePath, scenario = scenario)
            },
        ) { page ->
            asyncSetup(page) {
                openedPage = this
                goto(setupUrl)
                context.startTracing()
            }
        } exercise {
            assertEquals(setupUrl, url, "Expected setup navigation before the recorded step")
            goto(recordedUrl)
            throw failure
        } verify {}
        val scenarioFailure = runCatching { scenario.await() }.exceptionOrNull()
        val navigationFailure = runCatching { openedPage.goto("about:blank") }.exceptionOrNull()
        val nextContext = withPlaywrightPage(failureTracePath = null) { it.context.native }
        object {
            val actual = scenarioFailure
            val closed = navigationFailure
            val reusedContext = nextContext === openedPage.context.native
        }
    } verify { result ->
        assertSame(failure, result.actual)
        assertContains(result.closed?.message.orEmpty(), "has been closed")
        assertFalse(result.reusedContext)
        val trace = jsZip.loadAsync(readFileSync(tracePath), json("checkCRC32" to true)).await()
        val events = requireNotNull(trace.file("trace.trace")).async("string").await()
        val navigations = events.lineSequence().filter { it.contains("\"method\":\"goto\"") }.joinToString("\n")
        assertContains(navigations, recordedUrl)
        assertFalse(navigations.contains(setupUrl), "Setup navigation was recorded")
    }

    @Test
    fun retainedTracePrintsCommandsWithAShellQuotedPath() = traceSetup.with({ directory ->
        object {
            val tracePath = path.join(directory, "trace's recording.zip")
            val failure = IllegalStateException("recording failed")
            val command = requireNotNull(process.env["JSMINTS_PLAYWRIGHT_SHOW_TRACE_COMMAND"])
            val cli = requireNotNull(process.env["JSMINTS_PLAYWRIGHT_CLI"])
        }
    }) exercise {
        val stdout = process.stdout.asDynamic()
        val original = stdout.write
        val output = StringBuilder()
        stdout.write = { message: String ->
            output.append(message)
            true
        }
        val actual = try {
            runCatching {
                withPlaywrightPage(failureTracePath = tracePath) { throw failure }
            }.exceptionOrNull()
        } finally {
            stdout.write = original
        }
        val captured = output.toString()
        val directCommand = captured.lineSequence().first { it.startsWith("Or directly: ") }.removePrefix("Or directly: ")
        val help = ChildProcess.execFileSync("sh", arrayOf("-c", "$directCommand --help"), json("encoding" to "utf8"))
        Triple(actual, captured, help)
    } verify { result ->
        assertSame(failure, result.first)
        assertTrue(command.startsWith("./gradlew -p "))
        assertTrue(command.endsWith(" ':playwright:showPlaywrightTrace'"))
        assertTrue(cli.endsWith("/node_modules/playwright/cli.js"))
        val quotedPath = "'" + tracePath.replace("'", "'\\''") + "'"
        assertContains(result.second, "Open it with: $command --trace=$quotedPath")
        fun quote(value: String) = "'" + value.replace("'", "'\\''") + "'"
        assertContains(result.second, "Or directly: ${quote(process.execPath)} ${quote(cli)} show-trace $quotedPath")
        assertContains(result.third, "show-trace")
    }

    @Test
    fun failureBeforeTracingStartsKeepsTheOriginalFailureWithoutAnArtifact() = traceSetup.with({ directory ->
        object {
            val tracePath = path.join(directory, "unstarted.zip")
            val failure = IllegalStateException("setup failed")
        }
    }) exercise {
        runCatching {
            withPlaywrightPage(startTracingAutomatically = false, failureTracePath = tracePath) { throw failure }
        }.exceptionOrNull()
    } verify { actual ->
        assertSame(failure, actual)
        assertTrue(failure.suppressedExceptions.isEmpty())
        assertFalse(existsSync(tracePath))
    }

    @Test
    fun discardingTheRecordingPreventsFailureRetention() = traceSetup.with({ directory ->
        object {
            val tracePath = path.join(directory, "discarded.zip")
            val failure = IllegalStateException("failed after discard")
        }
    }) exercise {
        runCatching {
            withPlaywrightPage(failureTracePath = tracePath) { page ->
                page.context.stopTracing()
                throw failure
            }
        }.exceptionOrNull()
    } verify { actual ->
        assertSame(failure, actual)
        assertTrue(failure.suppressedExceptions.isEmpty())
        assertFalse(existsSync(tracePath))
    }

    @Test
    fun failedTraceExportKeepsTheOriginalFailureAndClosesTheContext() = traceSetup.with({ directory ->
        object {
            val tracePath = directory
            val failure = IllegalStateException("scenario failed before export")
        }
    }) exercise {
        lateinit var openedContext: BrowserContext
        val actual = runCatching {
            withPlaywrightPage(failureTracePath = tracePath) { page ->
                openedContext = page.context
                throw failure
            }
        }.exceptionOrNull()
        actual to openedContext
    } verify { result ->
        assertSame(failure, result.first)
        assertContains(failure.suppressedExceptions.single().message.orEmpty(), "EISDIR")
        val closed = runCatching { result.second.newPage() }.exceptionOrNull()
        assertContains(closed?.message.orEmpty(), "has been closed")
    }

    @Test
    fun templateTeardownUsesTheLivePageAndRetainsATraceOnFailure() = traceSetup.with({ directory ->
        object {
            val tracePath = path.join(directory, "teardown.zip")
            val failure = IllegalStateException("teardown failed")
        }
    }) exercise {
        val scenario = playwrightSetupFrom(
            run = { scenario -> playwrightTest(failureTracePath = tracePath, scenario = scenario) },
        ) { page ->
            asyncSetup(page) { goto("about:blank#setup") }
        } exercise {
            goto("about:blank#exercise")
            url
        } verifyAnd { result ->
            assertEquals("about:blank#exercise", result)
        } teardown { result ->
            assertEquals("about:blank#exercise", result)
            goto("about:blank#teardown")
            throw failure
        }
        runCatching { scenario.await() }.exceptionOrNull()
    } verify { actual ->
        assertSame(failure, actual)
        val trace = jsZip.loadAsync(readFileSync(tracePath), json("checkCRC32" to true)).await()
        val events = requireNotNull(trace.file("trace.trace")) { "Expected browser events in $tracePath" }
        assertContains(events.async("string").await(), "about:blank#teardown")
    }

    @Test
    fun passingScenarioDiscardsItsTrace() = traceSetup.with({ directory -> path.join(directory, "success.zip") }) exercise {
        val scenario = tracedSetup(this) { it } exercise {
            url
        } verify { result ->
            assertEquals("about:blank", result)
        }
        scenario.await()
        existsSync(this)
    } verify { traceExists ->
        assertFalse(traceExists)
    }

    private fun failingScenario(scenario: (PlaywrightSetup<Page>, Throwable) -> Promise<Unit>) = traceSetup.with({ directory ->
        object {
            val tracePath = path.join(directory, "failure.zip")
            val failure = IllegalStateException("scenario failed")
        }
    }) exercise {
        lateinit var openedPage: Page
        val setup = tracedSetup(tracePath) { page ->
            openedPage = page
            page
        }
        val actual = runCatching { scenario(setup, failure).await() }.exceptionOrNull()
        actual to openedPage
    } verify { result ->
        val actual = result.first
        val page = result.second
        assertSame(failure, actual)
        assertTrue(existsSync(tracePath), "Expected trace at $tracePath")
        val closed = runCatching { page.goto("about:blank") }.exceptionOrNull()
        assertContains(closed?.message.orEmpty(), "has been closed")
    }
    private fun tracedSetup(tracePath: String, prepare: suspend (Page) -> Page) = playwrightSetupFrom(
        run = { scenario -> playwrightTest(failureTracePath = tracePath, scenario = scenario) },
    ) { page ->
        asyncSetup.with({ prepare(page) })
    }
}

private external interface FetchResponse {
    val status: Int
}

@JsModule("jszip")
private external val jsZip: ZipReader

private external interface ZipReader {
    fun loadAsync(data: Any?, options: Json): Promise<TraceArchive>
}

private external interface TraceArchive {
    fun file(name: String): TraceEntry?
}

private external interface TraceEntry {
    fun async(type: String): Promise<String>
}

@JsModule("node:child_process")
private external object ChildProcess {
    fun execFileSync(file: String, args: Array<String>, options: Json): String
}
