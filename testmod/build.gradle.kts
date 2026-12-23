@file:Suppress("UnstableApiUsage")

import net.msrandom.stubs.GenerateStubApi
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    idea

    alias(libs.plugins.cloche)

    kotlin("jvm")

    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)

    alias(libs.plugins.compose)
}

repositories {
    mavenCentral()
    google()

    maven("https://maven.terraformersmc.com/") { name = "Terraformers" }
    maven("https://repo.nyon.dev/releases") { name = "KLF" }
    maven("https://maven.architectury.dev/") { name = "Architectury " }
    maven("https://maven.resourcefulbees.com/repository/maven-public/") { name = "Terrarium" }

    cloche {
        librariesMinecraft()
        main()
        mavenNeoforged()
        mavenNeoforgedMeta()
        mavenFabric()
        mavenParchment()
    }
}

val id: String by project

cloche {
    metadata {
        val name: String by project
        val license: String by project
        val description: String by project
        val authors: String by project
        val contributors: String by project

        modId = "${id}_test"
        this.name = name
        this.license = license
        this.description = description

        authors.split(',').map { it.trim() }.forEach { author(it) }
        contributors.split(',').map { it.trim() }.forEach { contributor(it) }
    }

    minecraftVersion = libs.versions.minecraft.get()

    mappings {
        official()
        parchment(libs.versions.parchment.get())
    }

    common {
        accessWideners.from(project(":klib").file("src/common/main/klib.accesswidener"))

        dependencies {
            compileOnly(libs.kotlin.stdlib)
            compileOnly(libs.kotlinx.serialization.asProvider())
            compileOnly(libs.kotlinx.serialization.json)
            compileOnly(libs.kotlinx.serialization.cbor)

            modImplementation(projects.klib)
        }
    }

    neoforge {
        loaderVersion = libs.versions.neoforge.loader.get()

        metadata {
            modLoader = "klf"
            loaderVersion("1")

            require(id, project.version.toString())
            require("architectury", libs.versions.architectury.get())
        }

        dependencies {
            modImplementation(stripIncludes(libs.kotlin.neoforge))
            modImplementation(libs.architectury.neoforge)

            modApi(libs.csl.neoforge)

            legacyClasspath(dependencies.kotlin("reflect").toString())

            legacyClasspath(libs.kotlinx.serialization.json)
            legacyClasspath(libs.kotlinx.serialization.cbor)
            legacyClasspath(libs.kotlinx.serialization.nbt)

            legacyClasspath(compose.dependencies.runtime)
        }
    }

    fabric {
        loaderVersion = libs.versions.fabric.loader.get()

        includedClient()

        metadata {
            entrypoint("main") {
                value = "xyz.milosworks.ktest.fabric.KTestFabric"
                adapter = "kotlin"
            }
            entrypoint("client") {
                value = "xyz.milosworks.ktest.fabric.KTestFabric"
                adapter = "kotlin"
            }

            require(id, project.version.toString())
            require("fabric-language-kotlin", libs.versions.kotlin.fabric.get())
            require("fabric-api", libs.versions.fabric.api.get())
            require("architectury", libs.versions.architectury.get())
            suggest("modmenu", "11.0.4")
        }

        dependencies {
            fabricApi(libs.versions.fabric.api.get())

            modImplementation(libs.kotlin.fabric)
            modImplementation(libs.architectury.fabric)

            modImplementation("com.terraformersmc:modmenu:11.0.4")

            modApi(libs.csl.fabric)
        }
    }

    targets.all {
        runs {
            client {
                arguments.addAll("--username", "Vyrek_", "--quickPlaySingleplayer", "Test")
                jvmArguments.add("-XX:+AllowEnhancedClassRedefinition")
            }
        }
    }
}

dependencies {
    compileOnly(projects.klib)
}

if (System.getProperty("idea.sync.active", "false").toBoolean()) {
    val klibCommonClasses = files(
        project(":klib").layout.buildDirectory.dir("classes/java/main"),
        project(":klib").layout.buildDirectory.dir("classes/kotlin/main"),
    )

    sourceSets.matching { it.name == "neoforge" || it.name == "fabric" }.configureEach {
        compileClasspath += klibCommonClasses
    }
}

java {
    withSourcesJar()
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs =
            listOf("-Xmulti-platform", "-Xno-check-actual", "-Xexpect-actual-classes", "-Xcontext-parameters")
    }
    jvmToolchain(21)
}

tasks.named<GenerateStubApi>("createCommonApiStub") {
    excludes.add(projects.klib.group!!)
}

tasks.withType<KotlinCompile> {
    compilerOptions {
        optIn.add("kotlinx.serialization.ExperimentalSerializationApi")
    }
}
