// Kotlin's publication helpers need a patched, matching set of Bouncy Castle modules.
configurations.matching { it.name == "kotlinBouncyCastleConfiguration" }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.bouncycastle" && requested.version == "1.84") {
            useVersion("1.87")
        }
    }
}
