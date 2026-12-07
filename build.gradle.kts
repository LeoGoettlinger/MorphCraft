plugins {
    id("java")
}

group = "net.samplecraft"
version = "1.0.0"
description = "MorphCraft - serverseitiges Morph-Plugin für Paper 26.2 und 26.3"

val paperVersion = providers.gradleProperty("paperVersion").orElse("26.3").get()
require(paperVersion in setOf("26.2", "26.3")) {
    "Unsupported Paper version '$paperVersion'. Choose -PpaperVersion=26.2 or 26.3."
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral {
        content {
            // Paper API versions are only published on PaperMC; avoid metadata lookups on Maven Central.
            excludeGroup("io.papermc.paper")
        }
    }
    maven("https://repo.papermc.io/repository/maven-public/") {
        name = "papermc"
    }
    maven("https://mvn.lib.co.nz/public/") {
        name = "libsdisguises"
    }
    maven("https://repo.lucko.me/") {
        name = "luckperms"
    }
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/") {
        name = "placeholderapi"
    }
}

dependencies {
    // Select a Paper API line with -PpaperVersion=26.2 or -PpaperVersion=26.3.
    // Dynamic build resolution keeps this compatible with the current stable build in each line.
    compileOnly("io.papermc.paper:paper-api:$paperVersion.build.+")

    // 11.x only targets the earlier 26.1 line; 26.11.10 includes 26.2/26.3 support.
    compileOnly("me.libraryaddict.disguises:libsdisguises:26.11.10")
    compileOnly("net.luckperms:api:5.4")
    compileOnly("me.clip:placeholderapi:2.11.6")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
        options.release.set(25)
    }
    processResources {
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") {
            expand("paperApiVersion" to paperVersion)
        }
    }
    test {
        useJUnitPlatform()
        testLogging {
            events("failed")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            showExceptions = true
            showCauses = true
            showStackTraces = true
        }
    }
    jar {
        archiveBaseName.set("MorphCraft")
        archiveVersion.set(project.version.toString())
        archiveClassifier.set("paper-$paperVersion")
    }
}
