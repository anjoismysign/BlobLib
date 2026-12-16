plugins {
    `java-library`
    `maven-publish`
    alias(libs.plugins.shadow)
}

group = "io.github.anjoismysign"
version = "1.703"
description = "bloblib"

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

repositories {
    mavenLocal()
    maven("https://mvn.lib.co.nz/public")
    maven("https://repo.extendedclip.com/releases/")
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://libraries.minecraft.net/")
    maven("https://maven.enginehub.org/repo/")
    maven("https://jitpack.io")
    maven("https://repo.md-5.net/content/groups/public/")
    maven("https://repo.fancyinnovations.com/releases")
    maven("https://maven.devs.beer/") { name = "matteodev" }
    maven("https://repo.skriptlang.org/releases")
    maven("https://repo.opencollab.dev/main/") { name = "opencollab" }
}

dependencies {
    // Shaded into BlobLib. The io.github.anjoismysign projects come from
    // github.com/anjoismysign, built and installed in maven local.
    // TODO: Automate process for new contributors
    api(libs.anjo.core)
    api(libs.skeramidcommands)
    api(libs.holoworld)
    api(libs.psa.api)
    api(libs.psa.sql)
    api(libs.psa.mongo)
    api(libs.winona)
    api(libs.aesthetic)
    api(libs.blobutil)
    api(libs.bukkit.vector)
    api(libs.bukkit.blockfaceutil)
    api(libs.bukkit.chainedtask)
    api(libs.bukkit.cuboid)
    api(libs.bukkit.structrador)

    // Vault is a soft dependency: BlobLib only reaches its classes when it's installed
    compileOnlyApi(libs.vault.api)
    compileOnly(libs.classgraph)
    compileOnly(libs.commons.lang3)
    compileOnly(libs.paper.api)
    compileOnly(libs.authlib)
    compileOnly(libs.worldguard.bukkit)
    compileOnly(libs.commons.io)
    compileOnly(libs.decentholograms)
    compileOnly(libs.placeholderapi)
    compileOnly(libs.libsdisguises)
    compileOnly(libs.zip4j)
    compileOnly(libs.fancyholograms)
    compileOnly(libs.itemsadder.api)
    compileOnly(libs.weaponmechanics)
    compileOnly(libs.mechanicscore)
    compileOnly(libs.skript)
    // Only to merge its resource pack, from mavenLocal
    compileOnly(libs.bettermodel.api) { isTransitive = false }
    compileOnly(libs.bettermodel.bukkit.api) { isTransitive = false }
    // For LA- items, its armors and to merge its resource pack, from mavenLocal
    compileOnly(libs.librearmors) { isTransitive = false }
    // Only for their forms: everything else they bring (an older Gson among it) comes from Paper
    compileOnly(libs.geyser.api) { isTransitive = false }
    compileOnly(libs.geyser.base.api) { isTransitive = false }
    compileOnly(libs.cumulus) { isTransitive = false }
    compileOnly(libs.floodgate.api) { isTransitive = false }
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }

    withType<Javadoc>().configureEach {
        options.encoding = "UTF-8"
    }

    shadowJar {
        archiveClassifier = ""
        archiveFileName = "${project.name}-${project.version}.jar"
    }
}

publishing {
    repositories {
        maven("https://maven.pkg.github.com/anjoismysign/BlobLib") {
            name = "GitHubPackages"
            credentials {
                username = System.getenv("GITHUB_ACTOR")
                    ?: providers.gradleProperty("gpr.user").orNull
                password = System.getenv("GITHUB_TOKEN")
                    ?: providers.gradleProperty("gpr.key").orNull
            }
        }
    }

    publications.create<MavenPublication>("maven") {
        artifact(tasks.shadowJar) {
            classifier = null
        }

        groupId = project.group.toString()
        // GitHub Packages rejects uppercase artifact ids with a 422
        artifactId = project.name.lowercase()
        version = project.version.toString()
    }
}
