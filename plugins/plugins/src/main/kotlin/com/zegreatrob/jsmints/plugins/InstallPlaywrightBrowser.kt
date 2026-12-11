package com.zegreatrob.jsmints.plugins

import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.Input
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "Installs browsers outside the build directory")
abstract class InstallPlaywrightBrowser : Exec() {
    @get:Input
    abstract val nodeExecutable: Property<String>

    @get:Input
    abstract val cliPath: Property<String>

    @get:Input
    abstract val systemDependencies: Property<Boolean>

    @get:Input
    abstract val engines: ListProperty<String>

    override fun exec() {
        val browsers = engines.get().distinct().map { engine ->
            require(engine in listOf("chromium", "firefox", "webkit")) { "Unsupported Playwright browser: $engine" }
            engine
        }
        commandLine = listOf(executable ?: nodeExecutable.get(), cliPath.get(), "install") +
            (if (systemDependencies.get()) listOf("--with-deps") else emptyList()) + browsers + args
        super.exec()
    }
}
