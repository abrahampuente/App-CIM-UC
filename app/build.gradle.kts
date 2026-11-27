import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.kover)
}

// Host del backend: api.host en local.properties (IP del PC para un dispositivo físico).
// Por defecto 10.0.2.2, que en el emulador apunta al localhost del PC.
val propiedadesLocales = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}
val apiHost: String = propiedadesLocales.getProperty("api.host")?.trim()?.takeIf { it.isNotEmpty() } ?: "10.0.2.2"

/*
 * Firma release (IE 3.3.1): credenciales desde keystore.properties en la raíz (ignorado por git; ver
 * keystore.properties.example) o, si no existe, desde variables de entorno (CIMUCE_STORE_FILE, CIMUCE_STORE_PASSWORD,
 * CIMUCE_KEY_ALIAS, CIMUCE_KEY_PASSWORD). Sin credenciales el build debug funciona igual, y empaquetar el release
 * falla con un mensaje claro (nunca se genera un APK release sin firmar).
 */
val propiedadesFirma = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}
fun datoFirma(clave: String, variable: String): String? =
    (propiedadesFirma.getProperty(clave) ?: System.getenv(variable))?.trim()?.takeIf { it.isNotEmpty() }

val firmaStoreFile = datoFirma("storeFile", "CIMUCE_STORE_FILE") ?: "keystore/cimuce-release.jks"
val firmaStorePassword = datoFirma("storePassword", "CIMUCE_STORE_PASSWORD")
val firmaKeyAlias = datoFirma("keyAlias", "CIMUCE_KEY_ALIAS") ?: "cimuce"
val firmaKeyPassword = datoFirma("keyPassword", "CIMUCE_KEY_PASSWORD") ?: firmaStorePassword
val archivoKeystore = rootProject.file(firmaStoreFile)
val faltaParaFirmar: String? = when {
    !archivoKeystore.exists() -> "no existe el keystore ${archivoKeystore.path}"
    firmaStorePassword == null -> "falta storePassword (keystore.properties o CIMUCE_STORE_PASSWORD)"
    else -> null
}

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
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "CATALOGO_BASE_URL", "\"http://$apiHost:8081/\"")
        buildConfigField("String", "VINCULACION_BASE_URL", "\"http://$apiHost:8082/\"")
    }

    signingConfigs {
        create("release") {
            if (faltaParaFirmar == null) {
                storeFile = archivoKeystore
                storePassword = firmaStorePassword
                keyAlias = firmaKeyAlias
                keyPassword = firmaKeyPassword
                enableV1Signing = false // minSdk 26: basta con v2 + v3 (v1/JAR solo hace falta bajo API 24)
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            // R8 (B8): reduce, ofusca y optimiza el código, y quita recursos sin uso. Reglas propias en
            // src/main/keepRules/rules.keep (en AGP 9 reemplaza a proguard-rules.pro); las bibliotecas aportan las suyas.
            isMinifyEnabled = true
            isShrinkResources = true
            if (faltaParaFirmar == null) signingConfig = signingConfigs.getByName("release")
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

/*
 * Cobertura con Kover (IE 3.2.1): se mide SOLO la lógica (ViewModels, repositorios, motor de sync, mappers,
 * parsers, validaciones y dominio) con los tests JVM del variant debug. Cada exclusión está justificada en
 * CLAUDE.md (D7.x) y docs/COBERTURA.md. Reportes: ./gradlew koverHtmlReportDebug koverXmlReportDebug
 * Regla: ≥ 80 % de líneas, verificada por koverVerifyDebug, que corre con ./gradlew check.
 */
kover {
    reports {
        filters {
            excludes {
                // UI declarativa: se valida en el emulador, no con tests JVM.
                annotatedBy(
                    "androidx.compose.runtime.Composable",
                    "androidx.compose.ui.tooling.preview.Preview"
                )
                packages(
                    "cl.uc.cimuce.ui.theme",
                    "cl.uc.cimuce.ui.components",
                    "cl.uc.cimuce.ui.navigation",
                    // CameraX + ML Kit: requiere cámara real (la decodificación la cubre un test instrumentado).
                    "cl.uc.cimuce.ui.screens.escaner.camara",
                    // DTOs @Serializable sin lógica (su parseo se prueba a través de los repositorios).
                    "cl.uc.cimuce.data.remote.dto"
                )
                classes(
                    // Pantallas, sheets y diálogos Compose (archivos *Kt con solo composables y sus lambdas).
                    "cl.uc.cimuce.ui.CimUcAppKt*",
                    "cl.uc.cimuce.ui.screens.*.*ScreenKt*",
                    "cl.uc.cimuce.ui.screens.*.*SheetKt*",
                    "cl.uc.cimuce.ui.screens.*.*DialogKt*",
                    "cl.uc.cimuce.ui.screens.detalle.SheetRelacionesKt*",
                    "cl.uc.cimuce.ui.screens.inicio.TarjetaClimaKt*",
                    "cl.uc.cimuce.ui.screens.inicio.ModoFeriaKt*",
                    "*ComposableSingletons*",
                    // Arranque y cableado de Android (sin lógica propia; DI manual).
                    "cl.uc.cimuce.MainActivity*",
                    "cl.uc.cimuce.CimuceApplication*",
                    "cl.uc.cimuce.di.*",
                    "cl.uc.cimuce.ui.AppViewModelProvider*",
                    // Envoltorios del framework que solo delegan en Android (ConnectivityManager, WorkManager,
                    // Room.databaseBuilder, Retrofit.Builder); su lógica de decisión vive en clases probadas.
                    "cl.uc.cimuce.data.red.MonitorConexionAndroid*",
                    "cl.uc.cimuce.data.sync.ProgramadorWorkManager*",
                    "cl.uc.cimuce.data.sync.TransaccionadorRoom*",
                    "cl.uc.cimuce.data.local.CimuceDatabase*",
                    "cl.uc.cimuce.data.remote.InterceptoresRedKt*",
                    // DTOs de Open-Meteo (@Serializable, sin lógica).
                    "cl.uc.cimuce.data.remote.externo.*Dto*",
                    // Código generado: Room, kotlinx.serialization y BuildConfig.
                    "*_Impl*",
                    "*\$\$serializer",
                    "*.BuildConfig"
                )
            }
        }
        verify {
            rule("Cobertura mínima de la lógica") {
                bound {
                    minValue = 80
                    coverageUnits = kotlinx.kover.gradle.plugin.dsl.CoverageUnit.LINE
                    aggregationForGroup = kotlinx.kover.gradle.plugin.dsl.AggregationType.COVERED_PERCENTAGE
                }
            }
        }
    }
}

// koverVerifyDebug corre con ./gradlew check (la tarea check de Android no depende de él por defecto).
tasks.named("check") { dependsOn("koverVerifyDebug") }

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
    testImplementation(libs.turbine)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// Sin credenciales, empaquetar el release falla con un mensaje claro (el debug y ./gradlew check no se ven afectados).
tasks.matching { it.name in setOf("packageRelease", "bundleRelease") }.configureEach {
    // Copia local: la acción no puede referenciar el script (configuration cache).
    val motivoSinFirma: String? = faltaParaFirmar
    doFirst {
        if (motivoSinFirma != null) {
            throw GradleException(
                "No se puede firmar el release: $motivoSinFirma. Copia keystore.properties.example a " +
                    "keystore.properties (o define CIMUCE_STORE_PASSWORD) y vuelve a ejecutar assembleRelease."
            )
        }
    }
}
