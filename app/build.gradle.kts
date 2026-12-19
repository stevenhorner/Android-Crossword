plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.stevenhorner.crossword"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.stevenhorner.crossword"
        minSdk = 26
        targetSdk = 35
        versionCode = 4
        versionName = "1.3"

        // Extra puzzles are downloaded from this file on the main branch (see puzzles/README.md).
        buildConfigField(
            "String",
            "FEED_URL",
            "\"https://raw.githubusercontent.com/stevenhorner/Android-Crossword/main/puzzles/feed.json\"",
        )
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.05.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    // Android's org.json is stubbed in local unit tests; use the real library there.
    testImplementation("org.json:json:20250517")
}

// FeedFileTest reads the puzzle feed, so re-run tests whenever it changes.
tasks.withType<Test>().configureEach {
    inputs.file(rootProject.file("puzzles/feed.json")).withPropertyName("puzzleFeed")
}
