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
        versionCode = 3
        versionName = "0.3.0"

        // Solo la versión de LiteRT para arm64-v8a (casi todos los celulares actuales): el APK pesa menos.
        // Ojo: así el APK no se instala en emuladores x86 ni en celulares muy antiguos de 32 bits.
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    // El modelo no se comprime dentro del APK para poder abrirlo con openFd (como en el lab15)
    androidResources {
        noCompress += "tflite"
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

    // LiteRT (antes TensorFlow Lite): ejecuta model.tflite en el celular
    implementation(libs.litert)

    // Pruebas unitarias que corren en la computadora (app/src/test)
    testImplementation(libs.junit)
}
