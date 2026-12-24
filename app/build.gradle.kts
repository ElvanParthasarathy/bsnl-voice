plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.iraparthasarathy.telecomplugin"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.iraps.bsnl.kural"
        minSdk = 26
        targetSdk = 36
        versionCode = (project.findProperty("overrideVersionCode") as? String)?.toIntOrNull() ?: 18
        versionName = (project.findProperty("overrideVersionName") as? String)?.takeIf { it.isNotBlank() } ?: "1.2.5"
        // Single place to update the GitHub Releases repository used by `debug` and `release`.
        buildConfigField("String", "GITHUB_RELEASES_REPO", "\"ElvanParthasarathy/bsnl-voice\"")
        buildConfigField("Boolean", "HAS_IN_APP_UPDATER", "true")
        buildConfigField("Boolean", "IS_PLAY_STORE_BUILD", "false")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    flavorDimensions += "dist"

    productFlavors {
        // Private / family flavor: Firebase Auth (Email + Google + Link/Unlink + Password) + allowlist + RTDB sync.
        create("personal") {
            dimension = "dist"
            buildConfigField("Boolean", "HAS_FIREBASE", "true")
        }
        // Public flavor: ZERO Firebase, ZERO sign-in, ZERO account/profile UI.
        create("public") {
            dimension = "dist"
            buildConfigField("Boolean", "HAS_FIREBASE", "false")
        }
    }

    buildTypes {
        // Single debug build (`personalDebug` only — `publicDebug` is disabled below).
        getByName("debug") {
            isMinifyEnabled = false
            buildConfigField("Boolean", "HAS_IN_APP_UPDATER", "true")
            buildConfigField("Boolean", "IS_PLAY_STORE_BUILD", "false")
        }
        // GitHub Releases builds (`personalRelease` & `publicRelease`): receive Release + Beta updates from GitHub.
        getByName("release") {
            isMinifyEnabled = false
            buildConfigField("Boolean", "HAS_IN_APP_UPDATER", "true")
            buildConfigField("Boolean", "IS_PLAY_STORE_BUILD", "false")
        }
        // Google Play builds (`personalPlayRelease` & `publicPlayRelease`): Play In-App Updates (IMMEDIATE), NO GitHub updater.
        create("playRelease") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            buildConfigField("Boolean", "HAS_IN_APP_UPDATER", "false")
            buildConfigField("Boolean", "IS_PLAY_STORE_BUILD", "true")
        }
    }

    sourceSets {
        getByName("public") {
            java.srcDir("src/publicNoAuth/java")
        }
        getByName("debug") {
            java.srcDir("src/withUpdater/java")
            manifest.srcFile("src/withUpdater/AndroidManifest.xml")
        }
        getByName("release") {
            java.srcDir("src/withUpdater/java")
            manifest.srcFile("src/withUpdater/AndroidManifest.xml")
        }
        getByName("playRelease") {
            java.srcDir("src/playstore/java")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

// Keep only ONE debug build (`personalDebug`): disable `publicDebug`.
androidComponents {
    beforeVariants(selector().withFlavor("dist" to "public").withBuildType("debug")) {
        it.enable = false
    }
}

// Keep google-services strictly isolated to the `personal` flavor.
tasks.configureEach {
    if (name.endsWith("GoogleServices") && !name.contains("Personal")) {
        enabled = false
    }
}

dependencies {
    implementation(files("libs/iraparthasarathy-sip-1.0.0.aar"))
    implementation("com.elvan:elvanNavil:0.2.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.media3:media3-exoplayer:1.8.0")
    implementation("androidx.media3:media3-common:1.8.0")

    // Firebase Auth, RTDB & Credential Manager exist ONLY in `personal` variants.
    "personalImplementation"(platform("com.google.firebase:firebase-bom:33.10.0"))
    "personalImplementation"("com.google.firebase:firebase-auth")
    "personalImplementation"("com.google.firebase:firebase-database")
    "personalImplementation"("com.google.firebase:firebase-analytics")
    "personalImplementation"("androidx.credentials:credentials:1.3.0")
    "personalImplementation"("androidx.credentials:credentials-play-services-auth:1.3.0")
    "personalImplementation"("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    // Google Play In-App Updates (same tech as Udukkai) exist ONLY in `playRelease` variants.
    "playReleaseImplementation"("com.google.android.play:app-update:2.1.0")
    "playReleaseImplementation"("com.google.android.play:app-update-ktx:2.1.0")
}
