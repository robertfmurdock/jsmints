package com.zegreatrob.jsmints.plugins

import org.jetbrains.kotlin.gradle.plugin.KotlinDependencyHandler

/** Declares an npm dependency using the version from this build's package.json. */
fun KotlinDependencyHandler.npm(name: String) {
    val constraints = project.extensions.getByName("jsconstraint") as JsConstraintExtension
    npm(name, constraints.versionFor(name))
}
