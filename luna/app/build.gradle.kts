plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "studio.luna"
    compileSdk = 36
    ndkVersion = "28.2.13676358"
    defaultConfig {
        val sideBySidePreview = providers.gradleProperty("sideBySidePreview").orNull == "true"
        val uiPreview = providers.gradleProperty("uiPreview").orNull == "true"
        applicationId = when {
            uiPreview -> "studio.luna.companion.uipreview"
            sideBySidePreview -> "studio.luna.companion.speedtest"
            else -> "studio.luna.companion"
        }
        manifestPlaceholders["appLabel"] = when {
            uiPreview -> "Luna UI Preview"
            sideBySidePreview -> "Luna Speed Test"
            else -> "Luna"
        }
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk { abiFilters += providers.gradleProperty("testAbi").orElse("arm64-v8a").get() }
        externalNativeBuild.cmake.arguments += "-DANDROID_STL=c++_static"
    }
    buildFeatures { compose = true }
    externalNativeBuild.cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" }
    buildTypes { release { isMinifyEnabled = true; isShrinkResources = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    implementation(platform("androidx.compose:compose-bom:2025.04.01"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
}
