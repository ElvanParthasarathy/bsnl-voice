plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.iraparthasarathy.telecomplugin"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.iraps.bsnl.kural"
        minSdk = 26
        targetSdk = 36
        versionCode = (project.findProperty("overrideVersionCode") as? String)?.toIntOrNull() ?: 19
        versionName = (project.findProperty("overrideVersionName") as? String)?.takeIf { it.isNotBlank() } ?: "1.2.6"
        buildConfigField("String", "GITHUB_RELEASES_REPO", "\"ElvanParthasarathy/bsnl-voice\"")
        buildConfigField("Boolean", "HAS_IN_APP_UPDATER", "true")
        buildConfigField("Boolean", "IS_PLAY_STORE_BUILD", "false")
        buildConfigField("Boolean", "HAS_FIREBASE", "false")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    flavorDimensions += "dist"

    productFlavors {
        // Open-source public build: zero Firebase, zero sign-in, local-only storage.
        create("public") {
            dimension = "dist"
            buildConfigField("Boolean", "HAS_FIREBASE", "false")
        }
    }

    buildTypes {
        getByName("debug") {
            isMinifyEnabled = false
            buildConfigField("Boolean", "HAS_IN_APP_UPDATER", "true")
            buildConfigField("Boolean", "IS_PLAY_STORE_BUILD", "false")
        }
        getByName("release") {
            isMinifyEnabled = false
            buildConfigField("Boolean", "HAS_IN_APP_UPDATER", "true")
            buildConfigField("Boolean", "IS_PLAY_STORE_BUILD", "false")
        }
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

dependencies {
    implementation(files("libs/iraparthasarathy-sip-1.0.0.aar"))
    implementation("com.elvan:elvanNavil:0.2.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.media3:media3-exoplayer:1.8.0")
    implementation("androidx.media3:media3-common:1.8.0")

    // Google Play In-App Updates exist ONLY in `playRelease`.
    "playReleaseImplementation"("com.google.android.play:app-update:2.1.0")
    "playReleaseImplementation"("com.google.android.play:app-update-ktx:2.1.0")
}
