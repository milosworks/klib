@file:Suppress("UnstableApiUsage")

import earth.terrarium.cloche.api.target.FabricTarget
import earth.terrarium.cloche.api.target.NeoforgeTarget
import net.msrandom.stubs.GenerateStubApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.jvm.JvmTargetValidationMode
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

    val common1211 = common("common:1.21.1") {
        accessWideners.from(project(":klib").file("src/common/1.21.1/main/klib.accesswidener"))

        dependencies {
            modImplementation(projects.klib)
        }
    }

    common {
        dependencies {
            compileOnly(libs.kotlin.stdlib)
            compileOnly(libs.kotlinx.serialization.asProvider())
            compileOnly(libs.kotlinx.serialization.json)
            compileOnly(libs.kotlinx.serialization.cbor)
        }
    }

    fun NeoforgeTarget.shared(minecraft: String, neoforge: String, architectury: String) {
        minecraftVersion = minecraft
        loaderVersion = neoforge

        metadata {
            modLoader = "klf"
            loaderVersion("1")

            require(id, project.version.toString())
            require("architectury", architectury)
        }

        dependencies {
            legacyClasspath(dependencies.kotlin("reflect").toString())

            legacyClasspath(libs.kotlinx.serialization.json)
            legacyClasspath(libs.kotlinx.serialization.cbor)
            legacyClasspath(libs.kotlinx.serialization.nbt)
            legacyClasspath(libs.kotlinx.serialization.toml)

            legacyClasspath(compose.dependencies.runtime)
        }
    }

    fun FabricTarget.shared(minecraft: String, fabricApi: String, architectury: String) {
        minecraftVersion = minecraft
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
            require("fabric-api", fabricApi)
            require("architectury", architectury)
        }

        dependencies {
            fabricApi(fabricApi)
        }
    }

    neoforge("neoforge:1.21.1") {
        dependsOn(common1211)
        shared(libs.versions.minecraft.mc1211.get(), libs.versions.neoforge.mc1211.get(), libs.versions.architectury.mc1211.get())

        mappings {
            official()
            parchment(libs.versions.parchment.mc1211.get())
        }

        dependencies {
            modImplementation(stripIncludes(libs.kotlin.neoforge.mc1211))
            modImplementation(libs.architectury.neoforge.mc1211)

            modApi(libs.csl.neoforge)
        }
    }

    fabric("fabric:1.21.1") {
        dependsOn(common1211)
        shared(libs.versions.minecraft.mc1211.get(), libs.versions.fabric.api.mc1211.get(), libs.versions.architectury.mc1211.get())

        mappings {
            official()
            parchment(libs.versions.parchment.mc1211.get())
        }

        dependencies {
            modImplementation(libs.kotlin.fabric)
            modImplementation(libs.architectury.fabric.mc1211)

            modApi(libs.csl.fabric)

            modImplementation("com.terraformersmc:modmenu:11.0.4")
        }
    }

    targets.all {
        val minecraft = name.substringAfter(':')

        runs {
            client {
                workingDirectory = layout.projectDirectory.dir("run/$minecraft")

                arguments.addAll("--username", "Vyrek_", "--quickPlaySingleplayer", "Test")
                jvmVersion = 25
                jvmArguments.add("-XX:+AllowEnhancedClassRedefinition")
            }
        }
    }
}

kotlin.sourceSets {
    main { kotlin.setSrcDirs(emptyList<File>()) }

    for (folder in listOf("common", "neoforge", "fabric")) {
        named("${folder}1211") { kotlin.srcDir("src/$folder/main/kotlin") }
    }
}

dependencies {
    "common1211CompileOnly"(projects.klib) { capabilities { requireCapability("$group:klib-common-1.21.1") } }
}

java {
    withSourcesJar()
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs =
            listOf("-Xmulti-platform", "-Xno-check-actual", "-Xexpect-actual-classes", "-Xcontext-parameters")
    }
    jvmToolchain(25)
}

tasks.withType<JavaExec>().configureEach {
    doFirst { workingDir.mkdirs() }
}

tasks.withType<GenerateStubApi> {
    excludes.add(projects.klib.group!!)
}

tasks.withType<KotlinCompile> {
    val since26 = name.contains("26")

    compilerOptions {
        optIn.add("kotlinx.serialization.ExperimentalSerializationApi")
        jvmTarget = if (since26) JvmTarget.JVM_24 else JvmTarget.JVM_21

        if (name.contains("ommon") || name == "compileKotlin") freeCompilerArgs.add("-Xjspecify-annotations=ignore")
    }
    jvmTargetValidationMode = JvmTargetValidationMode.IGNORE
}
