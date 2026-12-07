plugins {
    id("java")
}

group = "net.samplecraft"
version = "1.0.0"
description = "MorphCraft - serverseitiges Morph-Plugin (RANDOM / KILL_UNLOCK Modus)"

java {
    toolchain {
        // Minecraft/Paper 26.1.x class files require Java 25.
        // Gradle will auto-provision a JDK 25 toolchain if none is installed locally
        // (needs a working internet connection on first build).
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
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
    // Dynamic "latest build" resolution for the current Minecraft version.
    // Pin to a concrete build (e.g. "26.1.2.build.72-stable") instead if you need reproducible builds.
    compileOnly("io.papermc.paper:paper-api:26.1.2.build.+")

    // TODO: Prüfe vor dem Bauen die aktuell neueste Version auf
    // https://www.spigotmc.org/resources/libs-disguises-free.81/ bzw.
    // https://github.com/libraryaddict/LibsDisguises/releases und passe die Versionsnummer ggf. an.
    compileOnly("me.libraryaddict.disguises:libsdisguises:11.0.18")

    // Optional (nur compileOnly, softdepend in plugin.yml) - Plugin startet auch ohne diese.
    compileOnly("net.luckperms:api:5.4")
    // TODO: Prüfe vor dem Bauen die aktuell neueste Version auf
    // https://www.spigotmc.org/resources/placeholderapi.6245/ bzw. https://github.com/PlaceholderAPI/PlaceholderAPI/releases
    compileOnly("me.clip:placeholderapi:2.11.6")
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
        // Explicit --release flag: emits Java 25 bytecode and restricts the API surface
        // to what's actually available in JDK 25 (see JEP 247).
        options.release.set(25)
    }
    processResources {
        filteringCharset = "UTF-8"
    }
    jar {
        // No shading needed: paper-api and LibsDisguises are both compileOnly ("provided" by
        // the server / by the LibsDisguises plugin jar at runtime), so the output jar only
        // ever contains MorphCraft's own classes and resources.
        archiveBaseName.set("MorphCraft")
        archiveVersion.set(project.version.toString())
    }
    build {
        dependsOn(jar)
    }
}
