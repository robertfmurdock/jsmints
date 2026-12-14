package com.zegreatrob.jsmints.plugins

import org.jetbrains.kotlin.gradle.targets.js.npm.tasks.RootPackageJsonTask
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootEnvSpec
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootExtension

plugins.withType<YarnPlugin> {
    extensions.getByType<YarnRootExtension>().apply {
        // Keep the runner version selected by Kotlin and KFC while updating its dependencies.
        resolution("**/mocha/diff", ">=8.0.3 <10")
        resolution("**/mocha/glob", "^14.0.6")
        resolution("**/mocha/minimatch", "^11.0.8")
        resolution("**/mocha/serialize-javascript", "^7.1.3")
        resolution("**/karma-webpack/minimatch", "^11.0.8")
        resolution("**/readdir-glob/minimatch", "^11.0.8")
        // Both Cheerio selector packages still request css-what 6.
        resolution("**/cheerio-select/css-what", "^8.1.0")
        resolution("**/css-select/css-what", "^8.1.0")
    }

    val resolutions = extensions.getByType<YarnRootEnvSpec>().resolutions.map { entries ->
        entries.map { "${it.path} include=${it.includedVersions} exclude=${it.excludedVersions}" }
    }
    tasks.withType<RootPackageJsonTask>().configureEach {
        inputs.property("yarnResolutions", resolutions)
    }
}
