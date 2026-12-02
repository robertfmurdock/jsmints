package com.zegreatrob.jsmints.plugins

import org.jetbrains.kotlin.gradle.plugin.KotlinDependencyHandler

fun KotlinDependencyHandler.npmConstrained(name: String) {
    val constraints = project.extensions.getByName("jsconstraint") as JsConstraintExtension
    npm(name, constraints.versionFor(name))
}
