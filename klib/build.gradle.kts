@file:Suppress("UnstableApiUsage")

import earth.terrarium.cloche.api.target.FabricTarget
import earth.terrarium.cloche.api.target.NeoforgeTarget
import net.msrandom.stubs.GenerateStubApi
import org.gradle.api.component.AdhocComponentWithVariants
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.jvm.JvmTargetValidationMode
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

    common {
        dependencies {
            compileOnly(libs.kotlin.stdlib)
            compileOnly(libs.kotlinx.serialization.asProvider())
            compileOnly(libs.kotlinx.serialization.json)
            compileOnly(libs.kotlinx.serialization.cbor)

            api(libs.kotlinx.serialization.nbt)
            api(libs.kotlinx.serialization.toml)

            api(dependencies.compose.runtime)
        }
    }

    val common1211 = common("common:1.21.1") {
        withPublication()

        mixins.from(file("src/common/1.21.1/main/klib.mixins.json"))
        accessWideners.from(file("src/common/1.21.1/main/klib.accesswidener"))

        dependencies {
            compileOnly(libs.jei.mc1211)

            modCompileOnly(libs.emi.mc1211.get().module.toString()) {
                version { prefer("${libs.versions.emi.mc1211.get()}+neoforge") }
            }
        }
    }

    fun NeoforgeTarget.shared(minecraft: String, neoforge: String, architectury: String) {
        minecraftVersion = minecraft
        loaderVersion = neoforge

        metadata {
            modLoader = "klf"
            loaderVersion("1")

            require("architectury", architectury)
        }

        dependencies {
            legacyClasspath(libs.kotlinx.serialization.nbt)
            legacyClasspath(libs.kotlinx.serialization.toml)
            legacyClasspath(dependencies.compose.runtime)

            include(libs.kotlinx.serialization.nbt)
            include(libs.kotlinx.serialization.toml)
            include(dependencies.compose.runtime)
            include(libs.androidx.collection)
        }
    }

    fun FabricTarget.shared(minecraft: String, fabricApi: String, architectury: String) {
        minecraftVersion = minecraft
        loaderVersion = libs.versions.fabric.loader.get()

        includedClient()

        metadata {
            require("fabric-language-kotlin", libs.versions.kotlin.fabric.get())
            require("fabric-api", fabricApi)
            require("architectury", architectury)
        }

        dependencies {
            fabricApi(fabricApi)

            include(libs.kotlinx.serialization.nbt)
            include(libs.kotlinx.serialization.toml)
            include(dependencies.compose.runtime)
            include(libs.androidx.collection)
        }
    }

    neoforge("neoforge:1.21.1") {
        dependsOn(common1211)
        shared(libs.versions.minecraft.mc1211.get(), libs.versions.neoforge.mc1211.get(), libs.versions.architectury.mc1211.get())

        mappings {
            official()
            parchment(libs.versions.parchment.mc1211.get())
        }

        mixins.from(file("src/neoforge/1.21.1/main/klib-neoforge.mixins.json"))

        dependencies {
            modImplementation(libs.kotlin.neoforge.mc1211)
            modImplementation(libs.architectury.neoforge.mc1211)
            modImplementation(dependencies.kotlin("reflect").toString())

            modApi(libs.csl.neoforge)
            include(libs.csl.neoforge) { isTransitive = false }

            compileOnly(libs.jei.mc1211)

            modCompileOnly(libs.emi.mc1211) {
                version { strictly("${libs.versions.emi.mc1211.get()}+neoforge") }
            }
        }
    }

    fabric("fabric:1.21.1") {
        dependsOn(common1211)
        shared(libs.versions.minecraft.mc1211.get(), libs.versions.fabric.api.mc1211.get(), libs.versions.architectury.mc1211.get())

        mappings {
            official()
            parchment(libs.versions.parchment.mc1211.get())
        }

        mixins.from(file("src/fabric/1.21.1/main/klib-fabric.mixins.json"))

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
        }

        dependencies {
            modImplementation(libs.kotlin.fabric)
            modImplementation(libs.architectury.fabric.mc1211)

            modApi(libs.csl.fabric)
            include(libs.csl.fabric) { isTransitive = false }

            compileOnly(libs.jei.mc1211)

            modCompileOnly(libs.emi.mc1211) {
                version { strictly("${libs.versions.emi.mc1211.get()}+fabric") }
            }
        }
    }

    neoforge("neoforge:26.1.2") {
        shared(libs.versions.minecraft.mc2612.get(), libs.versions.neoforge.mc2612.get(), libs.versions.architectury.mc2612.get())

        dependencies {
            implementation(libs.kotlin.neoforge.mc26)
            implementation(libs.architectury.neoforge.mc2612)
            implementation(dependencies.kotlin("reflect").toString())
        }
    }

    fabric("fabric:26.1.2") {
        shared(libs.versions.minecraft.mc2612.get(), libs.versions.fabric.api.mc2612.get(), libs.versions.architectury.mc2612.get())

        dependencies {
            implementation(libs.kotlin.fabric)
            implementation(libs.architectury.fabric.mc2612)
        }
    }

    neoforge("neoforge:26.4.1") {
        shared(libs.versions.minecraft.mc2641.get(), libs.versions.neoforge.mc2641.get(), libs.versions.architectury.mc2641.get())

        dependencies {
            implementation(libs.kotlin.neoforge.mc26)
            implementation(libs.architectury.neoforge.mc2641)
            implementation(dependencies.kotlin("reflect").toString())
        }
    }

    fabric("fabric:26.4.1") {
        shared(libs.versions.minecraft.mc2641.get(), libs.versions.fabric.api.mc2641.get(), libs.versions.architectury.mc2641.get())

        dependencies {
            implementation(libs.kotlin.fabric)
            implementation(libs.architectury.fabric.mc2641)
        }
    }
}

kotlin.sourceSets {
    main { kotlin.setSrcDirs(emptyList<File>()) }
    named("common1211") { kotlin.srcDir("src/common/main/kotlin") }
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

tasks.named<Jar>("sourcesJar") {
    from("src/common/main/kotlin", "src/common/1.21.1/main/kotlin")
}

components.named<AdhocComponentWithVariants>("java") {
    addVariantsFromConfiguration(configurations["common1211ApiElements"]) {
        if (configurationVariant.name == "classes") skip()
    }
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

tasks.withType<GenerateStubApi> {
    excludes.add("net.benwoodworth")
    excludes.add("net.peanuuutz")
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
