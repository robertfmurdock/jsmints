package com.zegreatrob.jsmints.plugins

import org.gradle.api.DefaultTask
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "This task aggregates Playwright test runs")
abstract class PlaywrightRun : DefaultTask() {
    @get:Internal
    @Transient
    internal var applyFilter: (String) -> Unit = {}

    @Option(
        option = "tests",
        description = "Runs tests matching a name or Gradle pattern. Bare names match substrings. " +
            "See https://docs.gradle.org/current/userguide/java_testing.html#test_filtering",
    )
    fun tests(pattern: String) {
        applyFilter(pattern)
    }
}
