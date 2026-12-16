
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.FileInputStream
import java.util.Properties

plugins {
    id ("com.android.application")
    id ("org.jetbrains.kotlin.plugin.compose")
    id ("kotlinx-serialization")
    id ("com.google.devtools.ksp")
    id ("com.google.dagger.hilt.android")

    // Apply conditionally based on whether google-services.json exists
    id("com.google.gms.google-services") apply false
    id("com.google.firebase.crashlytics") apply false
}

val hasGoogleServices = file("google-services.json").exists()

if (hasGoogleServices) {
    pluginManager.apply("com.google.gms.google-services")
    pluginManager.apply("com.google.firebase.crashlytics")
} else {
    logger.warn("⚠️ google-services.json not found. Google Services and Crashlytics are disabled for this build.")
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

android {

    signingConfigs {
        create("release") {
            val keystoreFileEnv = System.getenv("KEYSTORE_FILE")
            val keystorePasswordEnv = System.getenv("KEYSTORE_PASSWORD")
            val keyAliasEnv = System.getenv("KEY_ALIAS")
            val keyPasswordEnv = System.getenv("KEY_PASSWORD")

            if (!keystoreFileEnv.isNullOrEmpty() && !keystorePasswordEnv.isNullOrEmpty() && !keyAliasEnv.isNullOrEmpty() && !keyPasswordEnv.isNullOrEmpty()) {
                storeFile = file(keystoreFileEnv)
                storePassword = keystorePasswordEnv
                keyAlias = keyAliasEnv
                keyPassword = keyPasswordEnv
            } else {
                val localPropertiesFile = file("C:\\Users\\amoledwatchfaces\\WatchFaceStudio\\keystore\\keystore.properties")
                val localKeystoreFile = file("C:\\Users\\amoledwatchfaces\\WatchFaceStudio\\keystore\\keystore.jks")
                if (localPropertiesFile.exists() && localKeystoreFile.exists()) {
                    val keystoreProperties = Properties().apply {
                        load(FileInputStream(localPropertiesFile))
                    }
                    storeFile = localKeystoreFile
                    keyAlias = keystoreProperties.getProperty("KEY_ALIAS")
                    storePassword = keystoreProperties.getProperty("STORE_PASSWORD")
                    keyPassword = keystoreProperties.getProperty("KEY_PASSWORD")
                } else {
                    val debugConfig = signingConfigs.getByName("debug")
                    storeFile = debugConfig.storeFile
                    storePassword = debugConfig.storePassword
                    keyAlias = debugConfig.keyAlias
                    keyPassword = debugConfig.keyPassword
                }
            }
        }
    }

    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.weartools.phonebattcomp"
        minSdk = 26
        targetSdk = 37
        versionCode = rootProject.extra["versionCode"] as Int
        versionName = rootProject.extra["versionName"] as String

        buildConfigField("String", "CAPABILITY_WEAR_APP", "\"phonebattcomp_wear_app\"")
        buildConfigField("String", "PLAY_STORE_APP_URI", "\"market://details?id=$applicationId\"")

        buildConfigField("boolean", "CRASHLYTICS_AVAILABLE", hasGoogleServices.toString())

        versionNameSuffix = "-mobile"
        versionCode = 10000 + (versionCode ?: 0)
    }

    testBuildType = "debug"

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    namespace = "com.weartools.phonebattcomp"
}

dependencies {

    // Coroutines
    implementation ("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation ("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.11.0")

    // Review & In-App Updates
    implementation ("com.google.android.play:review:2.0.2")
    implementation ("com.google.android.play:app-update:2.1.0")

    // Wearable
    implementation ("com.google.android.gms:play-services-wearable:20.0.1")
    implementation ("androidx.wear:wear-remote-interactions:1.2.0")

    // Splash Screen
    implementation ("androidx.core:core-splashscreen:1.2.0")

    // Compose
    implementation ("androidx.compose.material3:material3:1.5.0")
    implementation (platform("androidx.compose:compose-bom:2026.12.00"))
    implementation ("androidx.activity:activity-compose")
    implementation ("androidx.navigation:navigation-compose:2.10.2")
    implementation ("androidx.compose.material3:material3")
    implementation ("androidx.compose.material3:material3-window-size-class")
    implementation ("androidx.compose.ui:ui")
    implementation ("androidx.compose.ui:ui-graphics")
    implementation ("androidx.compose.ui:ui-tooling-preview")
    implementation ("androidx.compose.material:material-icons-extended")

    // Frosted glass backdrop blur
    implementation ("dev.chrisbanes.haze:haze:2.2.0")
    implementation ("dev.chrisbanes.haze:haze-blur:2.2.0")
    implementation ("dev.chrisbanes.haze:haze-blur-materials:2.2.0")

    implementation ("androidx.activity:activity-ktx:1.13.0")
    implementation ("androidx.core:core-ktx:1.19.1")
    implementation ("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation ("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")

    // Serialization
    implementation ("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")

    // Used for Datastore
    implementation ("androidx.datastore:datastore:1.3.0")

    // Coil
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Permissions
    implementation ("com.google.accompanist:accompanist-permissions:0.37.3")

    // Debug
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Hilt
    implementation ("androidx.hilt:hilt-navigation-compose:1.4.0")
    implementation ("com.google.dagger:hilt-android:2.61")
    ksp ("com.google.dagger:hilt-compiler:2.61")

    // Firebase
    implementation (platform("com.google.firebase:firebase-bom:35.3.0"))
    implementation ("com.google.firebase:firebase-crashlytics")
}