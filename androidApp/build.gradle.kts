import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.compose.compiler)
}

// Override with -PpintarApplicationId=<id> to build for another app registered in google-services.json.
val pintarApplicationId = providers.gradleProperty("pintarApplicationId").getOrElse("id.pintarpintar.companion.dev")

android {
    namespace = "com.getmobilestack.kmp.android"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        applicationId = pintarApplicationId
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0.1"
    }
    signingConfigs {
        val prop = Properties().apply {
            val localProperties = File(rootProject.rootDir, "local.properties")
            if (localProperties.exists()) load(FileInputStream(localProperties))
        }
        create("release") {
            storeFile = file("release_keystore.jks")
            storePassword = prop.getProperty("RELEASE_PASSWORD")
            keyAlias = "androidreleasekey"
            keyPassword = prop.getProperty("RELEASE_PASSWORD")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("debug") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
        getByName("release") {
            isMinifyEnabled = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {
    implementation(projects.shared)
    implementation(libs.kvault)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.fragment)
    implementation(libs.firebase.messaging)
}

// The Google Services plugin fails the build when its config does not list this application ID,
// so push stays off, with a warning, until the ID is registered in Firebase.
val googleServicesConfig = file("google-services.json")
if (googleServicesConfig.exists()) {
    if (googleServicesConfig.readText().contains("\"$pintarApplicationId\"")) {
        apply(plugin = "com.google.gms.google-services")
    } else {
        logger.warn("Firebase push is off: google-services.json does not list $pintarApplicationId.")
    }
}
