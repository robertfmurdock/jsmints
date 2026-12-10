package com.zegreatrob.jsmints.plugins

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.api.tasks.options.Option
import org.gradle.process.ExecOperations
import java.io.File
import javax.inject.Inject

@UntrackedTask(because = "The trace viewer is an interactive application.")
abstract class ShowPlaywrightTrace @Inject constructor(private val execOperations: ExecOperations) : DefaultTask() {
    @get:Internal
    abstract val traceDirectory: DirectoryProperty

    @get:Internal
    abstract val projectDirectory: DirectoryProperty

    @get:Internal
    abstract val nodeExecutable: Property<String>

    @get:Internal
    abstract val playwrightCli: RegularFileProperty

    @get:Internal
    @get:Option(option = "trace", description = "The trace archive to open.")
    abstract val trace: Property<String>

    @TaskAction
    fun show() {
        val directory = traceDirectory.get().asFile
        val archive = trace.orNull?.let { File(it).let { file -> if (file.isAbsolute) file else projectDirectory.file(it).get().asFile } }
            ?: directory.walkTopDown().filter { it.isFile && it.extension == "zip" }.maxByOrNull { it.lastModified() }
            ?: throw GradleException("No Playwright traces found in ${directory.absolutePath}")
        if (!archive.isFile) throw GradleException("Playwright trace not found: ${archive.absolutePath}")
        execOperations.exec {
            executable = nodeExecutable.get()
            args(playwrightCli.get().asFile.absolutePath, "show-trace", archive.absolutePath)
            workingDir = projectDirectory.get().asFile
        }
    }
}
