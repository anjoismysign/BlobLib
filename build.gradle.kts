plugins {
    `java-library`
    `maven-publish`
    id("com.gradleup.shadow") version "9.4.0"
}

repositories {
    mavenLocal()

    maven {
        url = uri("https://mvn.lib.co.nz/public")
    }

    maven { url = uri("https://oss.sonatype.org/content/repositories/snapshots") }

    maven {
        url = uri("https://repo.extendedclip.com/releases/")
    }

    maven {
        url = uri("https://repo.maven.apache.org/maven2/")
    }

    maven {
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }

    maven {
        url = uri("https://libraries.minecraft.net/")
    }

    maven {
        url = uri("https://maven.enginehub.org/repo/")
    }

    maven {
        url = uri("https://jitpack.io")
    }

    maven {
        url = uri("https://repo.md-5.net/content/groups/public/")
    }

    maven {
        url = uri("https://repo.fancyinnovations.com/releases")
    }

    maven {
        url = uri("https://maven.devs.beer/")
        name = "matteodev"
    }

    maven {
        url = uri("https://repo.skriptlang.org/releases")
    }

    maven {
        url = uri("https://repo.opencollab.dev/main/")
        name = "opencollab"
    }

}

dependencies {
    compileOnlyApi(libs.org.mongodb.bson)
    /*
     * Compile projects from github.com/anjoismysign
     * Install in maven local
     * TODO: Automate process for new contributors
     */
    api(libs.io.github.anjoismysign.anjo)
    api(libs.net.milkbowl.vault.vaultapi)
    api(libs.io.github.anjoismysign.skeramidcommands)
    api(libs.io.github.anjoismysign.holoworld)
    api(libs.io.github.anjoismysign.psa.api)
    api(libs.io.github.anjoismysign.psa.sql)
    api(libs.io.github.anjoismysign.psa.mongo)
    api(libs.io.github.anjoismysign.winona)
    api(libs.io.github.anjoismysign.aesthetic)
    api("io.github.anjoismysign:blobutil:1.0")
    api("io.github.anjoismysign:bukkit-vector:1.0")
    api("io.github.anjoismysign:bukkit-blockfaceutil:1.0")
    api("io.github.anjoismysign:bukkit-chainedtask:1.0")
    api("io.github.anjoismysign:bukkit-cuboid:1.0")
    api("io.github.anjoismysign:bukkit-structrador:1.0")
    compileOnly("io.github.classgraph:classgraph:4.8.157")
    compileOnly(libs.org.apache.commons.commons.lang3)
    compileOnly(libs.io.papermc.paper.paper.api)
    compileOnly(libs.com.mojang.authlib)
    compileOnly(libs.org.mongodb.mongodb.driver.sync)
    compileOnly(libs.com.sk89q.worldguard.worldguard.bukkit)
    compileOnly(libs.commons.io.commons.io)
    compileOnly(libs.com.github.decentsoftware.eu.decentholograms)
    compileOnly(libs.me.clip.placeholderapi)
    compileOnly("me.libraryaddict.disguises:libsdisguises:11.0.13")
    compileOnly(libs.net.lingala.zip4j.zip4j)
    compileOnly(libs.de.oliver.fancyholograms)
    compileOnly("dev.lone:api-itemsadder:4.0.10")
    compileOnly("com.cjcrafter:weaponmechanics:4.2.5")
    compileOnly("com.cjcrafter:mechanicscore:4.2.5")
    compileOnly("com.github.SkriptLang:Skript:2.12.2")
    // Only to merge its resource pack, from mavenLocal
    compileOnly("io.github.toxicity188:bettermodel-api:3.8.0") { isTransitive = false }
    compileOnly("io.github.toxicity188:bettermodel-bukkit-api:3.8.0") { isTransitive = false }
    // For LA- items, its armors and to merge its resource pack, from mavenLocal
    compileOnly("io.github.aceonion:LibreArmors:1.0") { isTransitive = false }
    // Only for their forms: everything else they bring (an older Gson among it) comes from Paper
    compileOnly("org.geysermc.geyser:api:2.12.1-SNAPSHOT") { isTransitive = false }
    compileOnly("org.geysermc.api:base-api:1.0.3") { isTransitive = false }
    compileOnly("org.geysermc.cumulus:cumulus:1.1.2") { isTransitive = false }
    compileOnly("org.geysermc.floodgate:api:2.2.5-SNAPSHOT") { isTransitive = false }
}

group = "io.github.anjoismysign"
version = "1.703"
description = "bloblib"
java.sourceCompatibility = JavaVersion.VERSION_25
java.targetCompatibility = JavaVersion.VERSION_25

publishing {
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/anjoismysign/BlobLib")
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

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.withType<Javadoc> {
    options.encoding = "UTF-8"
}

tasks.shadowJar {
    archiveClassifier.set("")
    archiveFileName.set("${project.name}-${project.version}.jar")
}
