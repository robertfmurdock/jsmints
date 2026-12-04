package com.zegreatrob.jsmints.plugins

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    id("com.zegreatrob.jsmints.plugins.publish")
    kotlin("multiplatform")
}

kotlin {
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    compilerOptions {
        freeCompilerArgs.add("-Xname-based-destructuring=name-mismatch")
    }
    jvmToolchain(21)
    jvm()
}

val processorLibraries = extensions.getByType<VersionCatalogsExtension>().named("libs")

dependencies {
    "jvmMainImplementation"(platform(project(":dependency-bom")))
    "jvmMainImplementation"("com.squareup:kotlinpoet-ksp")
    "jvmMainImplementation"(processorLibraries.findLibrary("com-google-devtools-ksp-symbol-processing-api").get())
}
