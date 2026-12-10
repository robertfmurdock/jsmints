package com.zegreatrob.wrapper.playwright

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Creates a browser and an isolated context for the scenario. A failing scenario retains its trace if configured. */
suspend fun <T> BrowserType.withPage(
    baseUrl: String? = null,
    headless: Boolean? = null,
    failureTracePath: String? = null,
    test: suspend (Page) -> T,
): T {
    val browser = launch(headless)
    return withCleanup({ browser.close() }) {
        browser.withPageInNewContext(baseUrl, failureTracePath, test = test)
    }
}

internal suspend fun <T> Browser.withPageInNewContext(
    baseUrl: String?,
    failureTracePath: String?,
    configuration: PlaywrightRunConfiguration = PlaywrightRunConfiguration(),
    startTracingAutomatically: Boolean = true,
    test: suspend (Page) -> T,
): T {
    val context = newContextWithOptions(configuration.contextOptions(baseUrl))
    suspend fun openPage(): Page {
        configuration.afterContext(context.native)
        return context.newPage().also { configuration.afterPage(it.native) }
    }
    return withCleanup({ context.close() }) {
        if (startTracingAutomatically && failureTracePath != null) context.startTracing()
        val result = try {
            test(openPage())
        } catch (failure: Throwable) {
            if (context.isTracing && failureTracePath != null) {
                withContext(NonCancellable) {
                    runCatching {
                        context.stopTracing(failureTracePath)
                        println("Playwright trace: $failureTracePath")
                        val command = traceViewerCommand()
                        if (command != null) println("Open it with: $command --trace=${shellQuote(failureTracePath)}")
                        val cli = TraceProcess.env["JSMINTS_PLAYWRIGHT_CLI"] as? String
                        if (!cli.isNullOrBlank()) {
                            println("Or directly: ${shellQuote(TraceProcess.execPath)} ${shellQuote(cli)} show-trace ${shellQuote(failureTracePath)}")
                        }
                    }
                        .exceptionOrNull()?.let(failure::addSuppressed)
                }
            }
            throw failure
        }
        if (context.isTracing) context.stopTracing()
        result
    }
}

internal suspend fun <T> withCleanup(cleanup: suspend () -> Unit, work: suspend () -> T): T {
    var failure: Throwable? = null
    try {
        return work()
    } catch (problem: Throwable) {
        failure = problem
        throw problem
    } finally {
        withContext(NonCancellable) {
            try {
                cleanup()
            } catch (cleanupFailure: Throwable) {
                val original = failure
                if (original == null) throw cleanupFailure
                original.addSuppressed(cleanupFailure)
            }
        }
    }
}

private fun traceViewerCommand(): String? = (TraceProcess.env["JSMINTS_PLAYWRIGHT_SHOW_TRACE_COMMAND"] as? String)?.takeIf { it.isNotBlank() }

private fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

@kotlin.js.JsModule("node:process")
private external object TraceProcess {
    val env: kotlin.js.Json
    val execPath: String
}
