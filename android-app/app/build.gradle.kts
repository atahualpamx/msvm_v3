plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.gms.google-services")
}

val baseUrlRelease = providers.gradleProperty("AMX_BASE_URL_RELEASE").getOrElse("")
val baseUrlDebug = providers.gradleProperty("AMX_BASE_URL_DEBUG").getOrElse("")
val certPin = providers.gradleProperty("AMX_CERT_PIN").getOrElse("")
fun fcm(nombre: String) = providers.gradleProperty(nombre).getOrElse("").trim()

android {
    namespace = "mx.amxshop.movil"
    compileSdk = 35

    defaultConfig {
        applicationId = "mx.amxshop.movil"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "FCM_PROJECT_ID", "\"${fcm("AMX_FCM_PROJECT_ID")}\"")
        buildConfigField("String", "FCM_APP_ID", "\"${fcm("AMX_FCM_APP_ID")}\"")
        buildConfigField("String", "FCM_API_KEY", "\"${fcm("AMX_FCM_API_KEY")}\"")
        buildConfigField("String", "FCM_SENDER_ID", "\"${fcm("AMX_FCM_SENDER_ID")}\"")
    }

    buildTypes {
        debug {
            buildConfigField("String", "BASE_URL", "\"$baseUrlDebug\"")
            buildConfigField("String", "CERT_PIN", "\"\"")
        }
        release {
            val pideRelease = gradle.startParameter.taskNames.any { it.contains("release", ignoreCase = true) }
            if (pideRelease && (!baseUrlRelease.startsWith("https://") || baseUrlRelease.contains("CAMBIAR"))) {
                throw GradleException("Configura AMX_BASE_URL_RELEASE (https://...) en gradle.properties antes de compilar release")
            }
            buildConfigField("String", "BASE_URL", "\"$baseUrlRelease\"")
            buildConfigField("String", "CERT_PIN", "\"$certPin\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.navigation:navigation-compose:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.jakewharton.retrofit:retrofit2-kotlinx-serialization-converter:1.0.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // Imágenes (foto de producto, logo de empresa) con caché en disco
    implementation("io.coil-kt:coil-compose:2.7.0")
    // Notificaciones push (se inicializa por código con los datos de gradle.properties; no requiere google-services.json)
    implementation(platform("com.google.firebase:firebase-bom:33.5.1"))
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.firebase:firebase-analytics")
    // Escáner de códigos de Google Play Services (no necesita permiso de cámara en la app)
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}