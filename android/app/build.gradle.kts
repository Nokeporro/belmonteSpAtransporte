// Configura cómo se compila la app, sus variantes, conexiones, firma y bibliotecas.
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// La dirección del servidor de release se recibe al compilar; no se toma la del emulador.
val apiBaseUrlRelease = providers.gradleProperty("belmonte.apiBaseUrl")

// El archivo privado de firma se indica desde propiedades locales de Gradle.
val keystoreRelease = providers.gradleProperty("belmonte.keystore.archivo")
// Firebase se activa solo si existe su archivo de configuración, que no se guarda en Git.
val firebaseConfigurado = file("google-services.json").isFile

// Lee ajustes privados del equipo; use cierra el archivo después de cargarlo.
val propiedadesLocales = Properties().apply {
    rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}
// Busca la clave de Places primero en Gradle, después en el entorno y finalmente en local.properties.
val placesApiKey = (
    providers.gradleProperty("PLACES_API_KEY").orNull
        ?: providers.environmentVariable("PLACES_API_KEY").orNull
        ?: propiedadesLocales.getProperty("PLACES_API_KEY")
        ?: ""
    ).trim()
// Rechaza caracteres que no puedan incorporarse con seguridad a una constante de compilación.
require(Regex("[A-Za-z0-9_-]*").matches(placesApiKey)) { "PLACES_API_KEY solo admite letras, dígitos, «-» y «_»." }

if (firebaseConfigurado) {
    apply(plugin = "com.google.gms.google-services")
}

// Identifica la app y fija las versiones de Android contra las que se compila y ejecuta.
android {
    namespace = "cl.belmontespa.myapplication"
    compileSdk {
        version = release(37)
    }

    // Son los valores comunes; cada variante puede reemplazarlos más abajo.
    defaultConfig {
        applicationId = "cl.belmontespa.myapplication"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Estas constantes permiten elegir servidor o demostración y activar los servicios disponibles.
        buildConfigField("boolean", "MODO_LOCAL", "false")
        buildConfigField("boolean", "CON_SEMILLA", "false")
        buildConfigField("boolean", "FIREBASE_CONFIGURADO", firebaseConfigurado.toString())
        buildConfigField("boolean", "PLACES_CONFIGURADO", placesApiKey.isNotEmpty().toString())
        buildConfigField("String", "PLACES_API_KEY", "\"$placesApiKey\"")
        buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8080/\"")
    }

    // Solo configura la firma de release si se proporcionó el archivo de claves.
    signingConfigs {
        if (keystoreRelease.isPresent) {
            create("release") {
                storeFile = file(keystoreRelease.get())
                storePassword = providers.gradleProperty("belmonte.keystore.password").get()
                keyAlias = providers.gradleProperty("belmonte.key.alias").get()
                keyPassword = providers.gradleProperty("belmonte.key.password").get()
            }
        }
    }

    // debug sirve para desarrollar; release para entregar; demo funciona con datos ficticios locales.
    buildTypes {
        debug {
            buildConfigField("boolean", "CON_SEMILLA", "false")
        }
        release {
            // Reduce y optimiza el código que se incluye en la entrega release.
            optimization {
                enable = true
            }
            buildConfigField("String", "API_BASE_URL", "\"${apiBaseUrlRelease.getOrElse("")}\"")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        // Hereda debug, pero usa Room y su semilla en vez del backend, Firebase y Places.
        create("demo") {
            initWith(getByName("debug"))
            buildConfigField("boolean", "MODO_LOCAL", "true")
            buildConfigField("boolean", "CON_SEMILLA", "true")
            buildConfigField("boolean", "FIREBASE_CONFIGURADO", "false")
            buildConfigField("boolean", "PLACES_CONFIGURADO", "false")
            buildConfigField("String", "PLACES_API_KEY", "\"\"")
            matchingFallbacks += "debug"
        }
    }

    // Fija las características de Java compatibles con el código compilado de la app.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Activa Compose para dibujar pantallas y BuildConfig para consultar las constantes anteriores.
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // Las pruebas de migración necesitan leer los esquemas anteriores de Room como archivos de entrada.
    sourceSets.getByName("androidTest").assets.directories.add("schemas")
}

// KSP genera el código de Room y guarda la descripción de sus tablas para comparar versiones.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Antes de compilar release exige que se haya indicado una dirección de servidor.
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    val url = apiBaseUrlRelease
    doFirst {
        check(url.isPresent) {
            "Falta -Pbelmonte.apiBaseUrl=http://<ip-del-anfitrion>:8080/ para compilar release."
        }
    }
}

// Bibliotecas de la app. Las que empiezan por test o androidTest se usan únicamente al probar.
dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)


    // Room guarda datos locales; DataStore conserva preferencias pequeñas, como la sesión.
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    // Convierte datos JSON y permite ejecutar tareas sin bloquear la interfaz.
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    // Retrofit y OkHttp hablan con el backend; WorkManager programa envíos en segundo plano.
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.androidx.work.runtime)

    // Escáner de QR, búsqueda de lugares y avisos enviados mediante Firebase.
    implementation(libs.play.services.code.scanner)
    implementation(libs.places)
    // Consulta visual de origen y destino; se crea únicamente al abrir «Ver mapa».
    implementation(libs.maplibre.compose)
    runtimeOnly(libs.maplibre.runtime)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Pruebas rápidas en la JVM, con un servidor HTTP simulado cuando hace falta.
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)

    // Pruebas que sí necesitan un teléfono o emulador y pueden tocar la interfaz y Room.
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.work.testing)
    androidTestImplementation(libs.okhttp.mockwebserver)
}
