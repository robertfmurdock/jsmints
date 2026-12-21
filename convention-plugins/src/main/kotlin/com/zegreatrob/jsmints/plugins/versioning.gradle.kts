package com.zegreatrob.jsmints.plugins

import nl.littlerobots.vcu.plugin.versionSelector

plugins {
    id("nl.littlerobots.version-catalog-update")
}

versionCatalogUpdate {
    val rejectRegex = "^[0-9.]+[0-9](-M[0-9]*|-RC.*|-beta.*|-alpha.*|-dev.*)$".toRegex(RegexOption.IGNORE_CASE)
    val excludedVersions = gradle.includedBuild("convention-plugins").projectDir.resolve("../gradle/vcu-exclusions.txt")
        .readLines()
        .map { it.substringBefore('#').trim() }
        .toSet()
    versionSelector { versionCandidate ->
        !rejectRegex.matches(versionCandidate.candidate.version) &&
            versionCandidate.candidate.displayName !in excludedVersions
    }
}
