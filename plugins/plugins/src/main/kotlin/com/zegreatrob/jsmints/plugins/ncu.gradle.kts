package com.zegreatrob.jsmints.plugins

import com.zegreatrob.jsmints.plugins.jspackage.JsPackageExtension
import java.io.File

plugins {
    id("com.zegreatrob.jsmints.plugins.jspackage")
}

val jspackage = extensions.getByName("jspackage") as JsPackageExtension

tasks {
    if (jspackage.exists) {
        kotlin.js().compilations.named("test").configure {
            register<NodeExec>("ncuUpgrade") {
                group = "dependency management"
                description = "Updates package.json dependencies using npm-check-updates."
                dependsOn("jsPublicPackageJson", ":kotlinNpmInstall")
                setup(this@configure)
                val packageJson = File(project.projectDir, "package.json")
                val configFile = file("$rootDir/.ncurc.json")
                inputs.files(provider { listOf(configFile, packageJson).filter { it.exists() } })
                outputs.file(packageJson)
                nodeCommand = "ncu"

                argumentList.set(
                    listOf(
                        "-u",
                        "--packageFile",
                        packageJson.absolutePath,
                        "--configFilePath",
                        configFile.absolutePath,
                    ),
                )
            }
        }
    }
}

if (jspackage.exists) {
    kotlin.sourceSets.named("jsTest") {
        dependencies {
            npm(
                "npm-check-updates",
                jspackage.dependencies()?.toMap()?.get("npm-check-updates")?.asText()
                    ?: jspackage.devDependencies()?.toMap()?.get("npm-check-updates")?.asText()
                    ?: PluginVersions.ncuVersion,
            )
        }
    }
}
