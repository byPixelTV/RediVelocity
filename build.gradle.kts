/*
 * Copyright (c) 2024-present byPixelTV & contributors.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 *  along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

import java.io.IOException
import org.apache.tools.ant.filters.ReplaceTokens
import org.bxteam.quark.gradle.QuarkModule
import org.bxteam.quark.gradle.ServerPlatform
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.5.0"
    id("com.gradleup.shadow") version "9.6.1"
    id("org.bxteam.quark") version "2.1.0"
    kotlin("plugin.serialization") version "2.5.0"
}

fun gitOutput(vararg args: String): String? {
    val process = ProcessBuilder("git", *args)
        .directory(rootDir)
        .redirectError(ProcessBuilder.Redirect.DISCARD)
        .start()
    val output = process.inputStream.bufferedReader().use { it.readText().trim() }
    return output.takeIf { process.waitFor() == 0 && it.isNotEmpty() }
}

fun getBuildVersion(): String {
    try {
        gitOutput("fetch", "--tags")
        val commit = gitOutput("rev-parse", "--short", "HEAD") ?: return "unknown"
        val tag = gitOutput("describe", "--tags", "--abbrev=0")?.removePrefix("v")
            ?: return "0.0.1+$commit"
        return if (gitOutput("rev-parse", "--abbrev-ref", "HEAD") == "release") tag else "$tag+$commit"
    } catch (_: IOException) {
        return "unknown"
    }
}

val versionString = getBuildVersion()

group = "dev.bypixel"
version = versionString

repositories {
    // maven central releases
    mavenCentral()

    // papermc
    maven {
        name = "papermc"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }

    // vulpescloud
    maven("https://repo.vulpesstudios.org/snapshots")
    maven("https://jitpack.io")
    maven("https://repo.bypixel.dev/snapshots")
    maven("https://repo.bypixel.dev/releases")


    // simplecloud
    maven("https://repo.simplecloud.app/snapshots")
    maven("https://buf.build/gen/maven")
}

dependencies {
    compileOnly("com.velocitypowered:velocity-api:4.4.1")
    compileOnly("org.slf4j:slf4j-api:2.0.20")

    implementation("dev.jorel:commandapi-velocity-shade:12.1.0")
    quark("dev.jorel:commandapi-kotlin-velocity:12.1.0")

    implementation("dev.dejvokep:boosted-yaml:1.3.8")
    implementation("org.bstats:bstats-velocity:3.2.1")

    quark("org.json:json:20250517")
    quark("com.github.ben-manes.caffeine:caffeine:3.3.1")
    quark("club.minnced:discord-webhooks:0.8.4")

    quark("com.squareup.okhttp3:okhttp:5.5.1")

    implementation("dev.bypixel:LettuceWrapper:0.5.2") {
        exclude(group = "io.lettuce", module = "lettuce-core")
        exclude(group = "org.json", module = "json")
        exclude(group = "org.jetbrains.kotlinx", module = "kotlinx-coroutines-core")
        exclude(group = "org.jetbrains.kotlinx", module = "kotlinx-coroutines-reactive")
    }

    quark("io.lettuce:lettuce-core:7.9.0.RELEASE") {
        exclude(group = "org.jetbrains.kotlinx", module = "kotlinx-coroutines-core")
        exclude(group = "org.jetbrains.kotlinx", module = "kotlinx-coroutines-reactive")
    }

    quark("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    quark("org.jetbrains.kotlinx:kotlinx-coroutines-reactive:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    implementation(kotlin("stdlib"))

    compileOnly("app.simplecloud.api.platform:velocity:0.0.5-dev.1745077021664-28517d8")

    val vulpesCloudVersion = "3.0.0"
    compileOnly("org.vulpesstudios.vulpescloud:bridge:$vulpesCloudVersion")
    compileOnly("org.vulpesstudios.vulpescloud:api:$vulpesCloudVersion")

    val cloudnetVersion = "4.0.0-RC18-SNAPSHOT"
    compileOnly("eu.cloudnetservice.cloudnet:bridge-api:$cloudnetVersion")
    compileOnly("eu.cloudnetservice.cloudnet:driver-api:$cloudnetVersion")
    compileOnly("eu.cloudnetservice.cloudnet:wrapper-jvm-api:$cloudnetVersion")
}

configurations.named("quark") {
    dependencies.withType<ModuleDependency>().configureEach {
        // The plugin JAR already provides the Kotlin standard library.
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")

        // Share Velocity's logging API and skip redundant annotation dependencies.
        exclude(group = "org.slf4j", module = "slf4j-api")
        exclude(group = "org.jspecify", module = "jspecify")
        exclude(group = "com.google.errorprone", module = "error_prone_annotations")
    }
}

quark {
    platform = ServerPlatform.VELOCITY
    modules(QuarkModule.DEPENDENCY)

    repositories {
        includeProjectRepositories()
    }

    // DO NOT relocate kotlinx or kotlin stdlib, it will throw errors when loading the plugin
    relocate("org.json", "dev.bypixel.redivelocity.libs.json")
    relocate("com.github.benmanes.caffeine", "dev.bypixel.redivelocity.libs.caffeine")
    relocate("dev.jorel.commandapi", "dev.bypixel.redivelocity.libs.commandapi")
    relocate("dev.dejvokep.boostedyaml", "dev.bypixel.redivelocity.libs.boostedyaml")
    relocate("com.squareup.okhttp3", "dev.bypixel.redivelocity.libs.okhttp3")
    relocate("io.lettuce", "dev.bypixel.redivelocity.libs.lettuce")
    // Netty's native loader only supports relocation by adding a package prefix.
    relocate("io.netty", "dev.bypixel.redivelocity.libs.io.netty")
    relocate("org.bstats", "dev.bypixel.redivelocity.libs.bstats")
}

sourceSets {
    getByName("main") {
        java {
            srcDir("src/main/java")
        }
        kotlin {
            srcDir("src/main/kotlin")
        }
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
        options.release.set(25)
    }
    compileKotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_25)
        }
    }

    processResources {
        filteringCharset = "UTF-8"
        inputs.property("pluginVersion", versionString)

        filesMatching("velocity-plugin.json") {
            filter<ReplaceTokens>("tokens" to mapOf("version" to versionString))
        }
    }

    jar {
        enabled = false
    }

    shadowJar {
        archiveBaseName.set("RediVelocity")
        archiveVersion.set(version.toString())
        archiveClassifier.set("")

        relocate("dev.bypixel.lettucewrapper", "dev.bypixel.redivelocity.libs.lettucewrapper")

        manifest {
            attributes(
                "Implementation-Version" to rootProject.version.toString(),
            )
        }
    }

    build {
        dependsOn(shadowJar)
    }
}
