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
        // One jar per group of Minecraft versions that share the same code (see stonecutter.properties.toml)
        // 1.21.1 later: it needs its own body system (no render states yet). Its settings stay in stonecutter.properties.toml
        versions("1.21.3", "1.21.4", "1.21.5", "1.21.8", "1.21.10", "1.21.11", "26.1.2", "26.2", "26.3", "26.4.1")
        vcsVersion = "26.4.1"
    }
}

rootProject.name = "rogos-death-animations"
