pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
    }
}

plugins {
    // Builds one jar per Minecraft version from the same code
    id("dev.kikugie.stonecutter") version "0.10"
    // Picks the right Loom for old (obfuscated) and new (26.x) Minecraft versions
    id("dev.kikugie.loom-back-compat") version "0.4.3"
    // Lets Gradle download the right Java version (21 for 1.21.x, 25 for 26.x)
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        // More versions get added once the features are done
        versions("1.21.11", "26.4.1")
        vcsVersion = "26.4.1"
    }
}

rootProject.name = "rogos-death-animations"
