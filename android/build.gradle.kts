// Archivo de Gradle principal: declara los plugins (se aplican en app/build.gradle.kts).
// AGP 9 ya incluye Kotlin; declarar kotlin-android aquí solo fija su versión.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
