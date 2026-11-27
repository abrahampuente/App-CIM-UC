import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

// Host del backend: api.host en local.properties (IP del PC para un dispositivo físico).
// Por defecto 10.0.2.2, que en el emulador apunta al localhost del PC.
val propiedadesLocales = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}
val apiHost: String = propiedadesLocales.getProperty("api.host")?.trim()?.takeIf { it.isNotEmpty() } ?: "10.0.2.2"

android {
    namespace = "cl.uc.cimuce"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.uc.cimuce"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "CATALOGO_BASE_URL", "\"http://$apiHost:8081/\"")
        buildConfigField("String", "VINCULACION_BASE_URL", "\"http://$apiHost:8082/\"")
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        // Los tests JVM usan android.util.Log y similares sin necesitar Robolectric.
        unitTests.isReturnDefaultValues = true
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

/**
 * Genera res/xml/network_security_config.xml: cleartext (HTTP) permitido SOLO para el emulador (10.0.2.2),
 * localhost y el api.host configurado. Se genera porque un XML de recursos no puede leer local.properties.
 */
abstract class GenerarNetworkSecurityConfig : DefaultTask() {
    @get:Input
    abstract val hosts: ListProperty<String>

    @get:OutputDirectory
    abstract val salida: DirectoryProperty

    @TaskAction
    fun generar() {
        val dominios = hosts.get().joinToString("\n") { "        <domain includeSubdomains=\"false\">$it</domain>" }
        val carpeta = salida.get().dir("xml").asFile.apply { mkdirs() }
        carpeta.resolve("network_security_config.xml").writeText(
            """
            |<?xml version="1.0" encoding="utf-8"?>
            |<!-- Generado por la tarea generarNetworkSecurityConfig (app/build.gradle.kts). No editar a mano. -->
            |<network-security-config>
            |    <base-config cleartextTrafficPermitted="false" />
            |    <domain-config cleartextTrafficPermitted="true">
            |$dominios
            |    </domain-config>
            |</network-security-config>
            |""".trimMargin()
        )
    }
}

val generarNetworkSecurityConfig = tasks.register<GenerarNetworkSecurityConfig>("generarNetworkSecurityConfig") {
    hosts.set(listOf("10.0.2.2", "localhost", apiHost).distinct())
}

androidComponents {
    onVariants { variant ->
        variant.sources.res?.addGeneratedSourceDirectory(
            generarNetworkSecurityConfig,
            GenerarNetworkSecurityConfig::salida
        )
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
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.extended)

    // Red
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    debugImplementation(libs.okhttp.logging)
    implementation(libs.kotlinx.coroutines.android)

    // Persistencia local
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    // Escáner QR del Modo Feria
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.camera.mlkit.vision)
    implementation(libs.mlkit.barcode.scanning)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
