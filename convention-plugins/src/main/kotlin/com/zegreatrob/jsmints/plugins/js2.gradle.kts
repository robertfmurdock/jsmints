package com.zegreatrob.jsmints.plugins

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    kotlin("multiplatform")
    id("com.zegreatrob.jsmints.plugins.reports")
    id("org.jmailen.kotlinter")
}

kotlin {
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    compilerOptions {
        allWarningsAsErrors = true
        freeCompilerArgs.add("-Xname-based-destructuring=name-mismatch")
    }
}

val jspackage = project.extensions.create<JsConstraintExtension>("jsconstraint")
configure<JsConstraintExtension> {
    json = File(rootDir, "dependency-bom/package.json").let {
        if (it.exists()) {
            it
        } else {
            File(rootDir, "../dependency-bom/package.json")
        }
    }
}
