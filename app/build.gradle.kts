import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    kotlin("android")
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Credenciales de firma leídas desde local.properties (no versionado).
// Si faltan, release se genera sin firmar en vez de romper el build.
val propiedadesLocales = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

val rutaKeystore = propiedadesLocales.getProperty("sanaesencia.storeFile")
val claveKeystore = propiedadesLocales.getProperty("sanaesencia.storePassword")
val aliasKeystore = propiedadesLocales.getProperty("sanaesencia.keyAlias")
val claveAlias = propiedadesLocales.getProperty("sanaesencia.keyPassword")

val firmaDisponible = !rutaKeystore.isNullOrBlank() &&
    !claveKeystore.isNullOrBlank() &&
    !aliasKeystore.isNullOrBlank() &&
    !claveAlias.isNullOrBlank() &&
    rootProject.file(rutaKeystore).exists()

android {
    namespace = "cl.sanaesencia.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.sanaesencia.app"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // URLs de los microservicios: se leen de local.properties (ver local.properties.example).
        // Fallback solo desarrollo: IP LAN de la PC para teléfono físico en la misma red WiFi.
        val props = Properties()
        val localFile = rootProject.file("local.properties")
        val ipDesarrollo = "192.168.1.91" // fallback solo desarrollo (IP LAN)
        if (localFile.exists()) localFile.inputStream().use { props.load(it) }
        buildConfigField("String", "AUTH_URL", "\"${props.getProperty("AUTH_URL", "http://$ipDesarrollo:8081/")}\"")
        buildConfigField("String", "CLINICA_URL", "\"${props.getProperty("CLINICA_URL", "http://$ipDesarrollo:8082/")}\"")
        buildConfigField("String", "TIENDA_URL", "\"${props.getProperty("TIENDA_URL", "http://$ipDesarrollo:8083/")}\"")
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
            if (firmaDisponible) {
                signingConfig = signingConfigs.create("release") {
                    storeFile = rootProject.file(rutaKeystore!!)
                    storePassword = claveKeystore
                    keyAlias = aliasKeystore
                    keyPassword = claveAlias
                }
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.extended)

    // ROOM
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Coil (carga de imágenes)
    implementation(libs.coil.compose)

    // Lottie (animaciones)
    implementation(libs.lottie.compose)

    // Red: Retrofit + OkHttp + Gson
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)

    // DataStore (tokens de sesión)
    implementation(libs.datastore.preferences)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}