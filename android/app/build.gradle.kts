// Configuración del módulo de la app: SDK, versión y librerías.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)   // compilador de Jetpack Compose
    alias(libs.plugins.ksp)              // genera el código de Room
}

android {
    namespace = "ec.edu.yachaytech.hemolearn"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "ec.edu.yachaytech.hemolearn"
        minSdk = 26          // Android 8.0 o superior
        targetSdk = 37
        versionCode = 2
        versionName = "0.2.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)

    // Jetpack Compose (la BOM elige versiones compatibles entre sí)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Room: base de datos local para guardar el progreso
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
}
