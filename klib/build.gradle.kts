@file:Suppress("UnstableApiUsage")

import net.msrandom.stubs.GenerateStubApi
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    idea

    alias(libs.plugins.cloche)

    `maven-publish`

    kotlin("jvm")

    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)

    alias(libs.plugins.compose)

}


repositories {
    mavenCentral()
    google()

    maven("https://repo.nyon.dev/releases") { name = "KLF" }
    maven("https://maven.architectury.dev/") { name = "Architectury " }
    maven("https://maven.resourcefulbees.com/repository/maven-public/") { name = "Terrarium" }

    exclusiveContent {
        forRepository {
            maven("https://api.modrinth.com/maven") { name = "Modrinth" }
        }
        filter { includeGroup("maven.modrinth") }
    }
    maven("https://modmaven.dev/") {
        name = "ModMaven"
        content { includeGroup("mezz.jei") }
    }

    cloche {
        librariesMinecraft()
        main()
        mavenNeoforged()
        mavenNeoforgedMeta()
        mavenFabric()
        mavenParchment()
    }
}

cloche {
    metadata {
        val id: String by project
        val name: String by project
        val license: String by project
        val description: String by project
        val authors: String by project
        val contributors: String by project

        modId = id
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
        mixins.from(file("src/common/main/klib.mixins.json"))
        accessWideners.from(file("src/common/main/klib.accesswidener"))

        dependencies {
            compileOnly(libs.kotlin.stdlib)
            compileOnly(libs.kotlinx.serialization.asProvider())
            compileOnly(libs.kotlinx.serialization.json)
            compileOnly(libs.kotlinx.serialization.cbor)

            api(libs.kotlinx.serialization.nbt)
            api(libs.kotlinx.serialization.toml)

            api(dependencies.compose.runtime)

            compileOnly(libs.jei)

            modCompileOnly(libs.emi.get().module.toString()) {
                version { prefer("${libs.versions.emi.get()}+neoforge") }
            }
        }
    }

    neoforge {
        loaderVersion = libs.versions.neoforge.loader.get()

        mixins.from(file("src/neoforge/main/klib-neoforge.mixins.json"))

        metadata {
            modLoader = "klf"
            loaderVersion("1")

            require("architectury", libs.versions.architectury.get())
        }

        dependencies {
            modImplementation(libs.kotlin.neoforge)
            modImplementation(libs.architectury.neoforge)

            modApi(libs.csl.neoforge)
            include(libs.csl.neoforge) { isTransitive = false }

            modImplementation(dependencies.kotlin("reflect").toString())

            legacyClasspath(libs.kotlinx.serialization.nbt)
            legacyClasspath(libs.kotlinx.serialization.toml)
            legacyClasspath(dependencies.compose.runtime)

            include(libs.kotlinx.serialization.nbt)
            include(libs.kotlinx.serialization.toml)
            include(dependencies.compose.runtime)
            include(libs.androidx.collection)

            compileOnly(libs.jei)

            modCompileOnly(libs.emi) {
                version { strictly("${libs.versions.emi.get()}+neoforge") }
            }
        }
    }

    fabric {
        loaderVersion = libs.versions.fabric.loader.get()

        includedClient()

        mixins.from(file("src/fabric/main/klib-fabric.mixins.json"))

        metadata {
            entrypoint("main") {
                value = "xyz.milosworks.klib.fabric.KLibFabric"
                adapter = "kotlin"
            }

            entrypoint("client") {
                value = "xyz.milosworks.klib.fabric.KLibFabric"
                adapter = "kotlin"
            }

            entrypoint("jei_mod_plugin") {
                value = "xyz.milosworks.klib.compat.KLibJeiPlugin"
            }

            entrypoint("emi") {
                value = "xyz.milosworks.klib.compat.KLibEmiPlugin"
            }

            require("fabric-language-kotlin", libs.versions.kotlin.fabric.get())
            require("fabric-api", libs.versions.fabric.api.get())
            require("architectury", libs.versions.architectury.get())
        }

        dependencies {
            fabricApi(libs.versions.fabric.api.get())

            modImplementation(libs.kotlin.fabric)
            modImplementation(libs.architectury.fabric)

            modApi(libs.csl.fabric)
            include(libs.csl.fabric) { isTransitive = false }

            include(libs.kotlinx.serialization.nbt)
            include(libs.kotlinx.serialization.toml)
            include(dependencies.compose.runtime)
            include(libs.androidx.collection)

            compileOnly(libs.jei)

            modCompileOnly(libs.emi) {
                version { strictly("${libs.versions.emi.get()}+fabric") }
            }
        }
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

publishing {
    publications {
        create<MavenPublication>("klib") {
            from(components["java"])
        }
    }

    repositories {
        maven(rootDir.resolve("repo/releases")) { name = "Site" }
    }
}

tasks.named<GenerateStubApi>("createCommonApiStub") {
    excludes.add("net.benwoodworth")
    excludes.add("net.peanuuutz")
}

tasks.withType<KotlinCompile> {
    compilerOptions {
        optIn.add("kotlinx.serialization.ExperimentalSerializationApi")
    }
}