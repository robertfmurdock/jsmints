package com.zegreatrob.jsmints.plugins

import org.gradle.api.logging.Logging
import org.gradle.api.tasks.testing.TestDescriptor
import org.gradle.api.tasks.testing.TestListener
import org.gradle.api.tasks.testing.TestOutputEvent
import org.gradle.api.tasks.testing.TestOutputListener
import org.gradle.api.tasks.testing.TestResult

/** Reports retained traces only when their owning test actually fails. */
class PlaywrightTraceDiagnostics :
    TestListener,
    TestOutputListener {
    private val output = mutableMapOf<TestDescriptor, StringBuilder>()

    override fun onOutput(testDescriptor: TestDescriptor, outputEvent: TestOutputEvent) {
        output.getOrPut(testDescriptor) { StringBuilder() }.append(outputEvent.message)
    }

    override fun afterTest(testDescriptor: TestDescriptor, result: TestResult) {
        val captured = output.remove(testDescriptor)?.toString() ?: return
        if (result.resultType == TestResult.ResultType.FAILURE) {
            captured.lineSequence().filter { it.startsWith("Playwright trace: ") || it.startsWith("Open it with: ") || it.startsWith("Or directly: ") }
                .forEach { Logging.getLogger(PlaywrightTraceDiagnostics::class.java).lifecycle(it) }
        }
    }

    override fun beforeTest(testDescriptor: TestDescriptor) = Unit
    override fun beforeSuite(suite: TestDescriptor) = Unit
    override fun afterSuite(suite: TestDescriptor, result: TestResult) = Unit
}
