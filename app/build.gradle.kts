plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// FFmpeg native libraries are produced by scripts/build_ffmpeg_android.sh (GitHub Actions does this).
// Without them the app still builds; FFmpeg-based formats (WMA etc.) are then reported as unavailable at runtime.
val ffmpegAbiDir = rootProject.file("ffmpeg-android/arm64-v8a")
val hasFfmpeg = ffmpegAbiDir.resolve("lib/libavcodec.a").exists()
if (project.hasProperty("meloa.requireFfmpeg") && !hasFfmpeg) {
    throw GradleException("FFmpeg libraries not found in $ffmpegAbiDir. Run scripts/build_ffmpeg_android.sh first.")
}

android {
    namespace = "app.meloa.player"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.meloa.player"
        minSdk = 29
        targetSdk = 35
        versionCode = 2
        versionName = "1.1.0"
    }

    if (hasFfmpeg) {
        ndkVersion = "27.2.12479018"
        defaultConfig {
            // The FFmpeg decoders are built for ARM64 only (target devices). Other ABIs run without them.
            ndk { abiFilters += "arm64-v8a" }
            externalNativeBuild {
                cmake { arguments += listOf("-DANDROID_STL=c++_static", "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON") }
            }
        }
        externalNativeBuild {
            cmake {
                path = file("src/main/cpp/CMakeLists.txt")
                version = "3.22.1"
            }
        }
    }

    // Release signing comes from environment variables only (GitHub Actions Secrets).
    // Nothing secret is ever committed. Without them the release APK is simply left unsigned.
    val keystorePath: String? = System.getenv("MELOA_KEYSTORE_FILE")
    signingConfigs {
        if (!keystorePath.isNullOrBlank() && file(keystorePath).exists()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("MELOA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("MELOA_KEY_ALIAS")
                keyPassword = System.getenv("MELOA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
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
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.runtime.saveable)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
