import java.util.Properties
import java.net.URI

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.compose.compiler)
}

val environment = Properties().apply {
    val envFile = rootProject.file(".env")
    if (envFile.exists()) envFile.inputStream().use { load(it) }
}
val configuredApiBaseUrl = providers.environmentVariable("API_BASE_URL")
    .orElse(environment.getProperty("API_BASE_URL") ?: "")
abstract class GenerateApiConfig : DefaultTask() {
    @get:Input abstract val apiBaseUrl: Property<String>
    @get:OutputDirectory abstract val outputDirectory: DirectoryProperty

    @TaskAction fun generate() {
        val value = apiBaseUrl.get().trim().trimEnd('/')
        val uri = runCatching { URI(value) }.getOrNull()
        require(uri?.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null && uri.path.isNullOrEmpty() && uri.query == null && uri.fragment == null && value.none { it in "\"\\\r\n" }) {
            "Set API_BASE_URL to an HTTPS URL in .env or the environment."
        }
        val output = outputDirectory.get().file("com/getmobilestack/kmp/pintar/config/ApiConfig.kt").asFile
        output.parentFile.mkdirs()
        output.writeText("package com.getmobilestack.kmp.pintar.config\n\nobject ApiConfig { const val BASE_URL = \"$value\" }\n")
    }
}
val generateApiConfig = tasks.register<GenerateApiConfig>("generateApiConfig") {
    apiBaseUrl.set(configuredApiBaseUrl)
    outputDirectory.set(layout.buildDirectory.dir("generated/apiConfig/commonMain"))
}

kotlin {
    androidTarget {
        compilations.all {
            kotlinOptions {
                jvmTarget = JavaVersion.VERSION_11.toString()
            }
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach {
        it.binaries.framework {
            baseName = "shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain { kotlin.srcDir(layout.buildDirectory.dir("generated/apiConfig/commonMain")) }
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.core)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)
            api(libs.napier)
            implementation(libs.kvault)
            implementation(libs.filekit.compose)
            implementation(libs.navigation.compose)
            implementation(libs.haze)
            implementation(libs.icons.lucide)
        }
        androidMain.dependencies {
            implementation(libs.ktor.okhttp)
            implementation(libs.androidx.activity.compose)
            implementation(libs.media3.exoplayer)
            implementation(libs.media3.ui)
        }
        iosMain.dependencies {
            implementation(libs.ktor.darwin)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.ktor.mock)
        }

        named { it.lowercase().startsWith("ios") }.configureEach {
            languageSettings {
                optIn("kotlinx.cinterop.ExperimentalForeignApi")
            }
        }
    }

    task("testClasses") // Fix for cannot locate tasks that match ':shared:testClasses'
}

tasks.configureEach {
    if (name.startsWith("compileKotlin") || name.startsWith("compileDebugKotlin") || name.startsWith("compileReleaseKotlin")) {
        dependsOn(generateApiConfig)
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.getmobilestack.kmp.resources"
    generateResClass = always
}

android {
    namespace = "com.getmobilestack.kmp"
    buildFeatures { buildConfig = true }
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
