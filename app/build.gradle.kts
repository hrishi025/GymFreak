import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

val admobAppId = providers.gradleProperty("ADMOB_APP_ID")
    .orElse("ca-app-pub-1227870778686447~4006881854")
    .get()
val admobBannerId = providers.gradleProperty("ADMOB_BANNER_ID")
    .orElse("ca-app-pub-1227870778686447/7772409031")
    .get()
// Optional hashed device IDs (comma-separated) that receive Google's test ads. Empty = live ads everywhere.
val admobTestDeviceIds = providers.gradleProperty("ADMOB_TEST_DEVICE_IDS")
    .orElse("")
    .get()
val uploadSigningPropertiesFile = rootProject.file("keystore.properties")
val uploadSigningProperties = Properties().apply {
    if (uploadSigningPropertiesFile.isFile) {
        uploadSigningPropertiesFile.inputStream().use { load(it) }
    }
}
val uploadKeystoreFile = uploadSigningProperties.getProperty("storeFile")
    ?.let { rootProject.file(it) }
val uploadStorePassword = uploadSigningProperties.getProperty("storePassword")
val uploadKeyAlias = uploadSigningProperties.getProperty("keyAlias")
val uploadKeyPassword = uploadSigningProperties.getProperty("keyPassword")
val uploadStoreType = uploadSigningProperties.getProperty("storeType") ?: "JKS"

android {
    namespace = "fitness.gymfreak.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "fitness.gymfreak.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        manifestPlaceholders["admobAppId"] = admobAppId
        buildConfigField("String", "ADMOB_BANNER_ID", "\"$admobBannerId\"")
        buildConfigField("String", "ADMOB_TEST_DEVICE_IDS", "\"$admobTestDeviceIds\"")
    }

    signingConfigs {
        create("upload") {
            storeFile = uploadKeystoreFile
            storePassword = uploadStorePassword
            keyAlias = uploadKeyAlias
            keyPassword = uploadKeyPassword
            storeType = uploadStoreType
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("upload")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.text.google.fonts)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.coil.network.okhttp)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.health.connect)
    implementation(libs.play.services.ads)
    implementation(libs.ump)

    testImplementation(libs.junit)
    testImplementation(libs.kxml2)
}
