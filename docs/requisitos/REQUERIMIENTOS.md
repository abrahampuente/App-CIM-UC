# Requerimientos — CIM UC Explora (MVP)

Textos oficiales del equipo (entregados en la Fase 8). Debajo de cada uno se indica cómo se verificó contra la app.
Verificación del 2026-11-27: build debug en el emulador Pixel 4a con el backend Docker (MySQL 8.4) en marcha.
Un requisito se marca **OK** solo si se comprobó en la app (y, cuando aplica, con tests).

## Requerimientos no funcionales

| Id | Texto | Evidencia | Estado |
|---|---|---|---|
| **NF1** (Plataforma) | La aplicación debe estar desarrollada en Kotlin nativo y optimizada para dispositivos móviles Android. | `app/src`: **139 archivos `.kt` y 0 `.java`**. Jetpack Compose + Material 3, `minSdk 26` / `targetSdk 37`, sin frameworks híbridos. Optimización: Room + Flows (sin bloquear el hilo principal), imágenes locales, APK release con R8 (minify + shrink de recursos, Fase 8B). Arranque en frío medido en debug: 1,6–2,4 s | OK |
| **NF2** (Usabilidad) | La interfaz debe priorizar la legibilidad, con flujos de navegación de máximo 3 niveles (Inicio > Listado > Detalle). | `Rutas.kt`: Inicio/Explorar/Novedades/Contacto son pestañas del mismo nivel y Detalle es el único destino más profundo. Relaciones, formulario y escáner van en bottom sheets o diálogos, que no suman niveles. La navegación cruzada **reemplaza** el detalle (`popUpTo(DETALLE) { inclusive = true }`). En el emulador: Explorar → Detalle → sheet → otra iniciativa → BACK vuelve a Explorar (no al detalle anterior). Legibilidad: tipografías serif para títulos e Inter para el cuerpo, textos ≥ 14 sp y `contentDescription` en íconos y avatares | OK |
| **NF3** (Privacidad y datos) | El MVP opera solo con datos ficticios, sintéticos, públicos o anonimizados, sin conexión a bases de datos productivas. | Seed sintético (26 ítems, 8 integrantes, 4 novedades) en ms-catalogo y en la app. MySQL local en Docker (solo `127.0.0.1:3307`) con credenciales de desarrollo, un usuario por servicio (B5). Las solicitudes de prueba usan datos inventados. Sin respaldo de datos (D7.3) | OK |

## Historias de usuario

| Id | Texto | Evidencia en la app | Estado |
|---|---|---|---|
| **HU1** | Como representante de una empresa constructora, quiero filtrar el catálogo de investigaciones usando categorías rápidas (ej. Sustentabilidad, Construcción), para encontrar rápidamente proyectos aplicables a las necesidades de mi rubro. | Perfil **Empresa** en el onboarding → Explorar: chips de área (fila desplazable) **"Construcción Industrializada" → 7 resultados**; **"Sustentabilidad" → 6 resultados**; se combinan con los chips de tipo (Proyectos / Capacidades I+D / Publicaciones) y con la búsqueda. Tests: `ExplorarViewModelTest` (área excluyente, combinación con tipo y texto) | OK |
| **HU2** | Como investigador de otra universidad, quiero visualizar el perfil de los integrantes dentro de un proyecto específico, para conocer quiénes lideran esa capacidad I+D y contactar para colaborar. | Detalle → "INTEGRANTES ASOCIADOS" (avatares: Mg. Felipe, Dr. Andrés, Arq. Camila) → al tocar uno se abre el **sheet del integrante** (nombre completo, rol "Coinvestigador", organización "Escuela de Ingeniería UC", "Participa en 10 iniciativas") → **Contactar** abre "Nueva solicitud" con el perfil del usuario y el mensaje "Me interesa colaborar con Dr. Andrés…". Tests: `DetalleViewModelTest` (equipo ordenado, iniciativas por integrante) | OK |

## Requerimientos funcionales

| Id | Texto | Evidencia | Estado |
|---|---|---|---|
| **F1** | Buscar y filtrar proyectos y capacidades I+D mediante categorías rápidas. | Explorar: chips de tipo y de área + búsqueda sin tildes. En el emulador: 26 → Proyectos 12 → Ingeniería Estructural 3 → "uniones" 1. Tests: `ExplorarViewModelTest`, `SeedLocalTest` | OK |
| **F2** | Vista de detalle con título, imagen, descripción, año, estado e integrantes. | Detalle de "Economía Circular y Desmontaje de Estructuras de Madera": imagen de cabecera, chip de tipo, área "Sustentabilidad", año **2024**, título, estado **"En curso"**, "DESCRIPCIÓN" y "INTEGRANTES ASOCIADOS" | OK |
| **F3** | Navegación cruzada proyecto ↔ integrantes. | Proyecto → integrante (sheet con sus iniciativas) → otra iniciativa ("Edificio Experimental de Seis Pisos en Madera") → BACK vuelve a la lista. Tests: `DetalleViewModelTest`, `CatalogoRepositoryFlowsTest` | OK |
| **F4** | Flujo de contacto institucional al presionar el botón de colaboración. | "Contactar →" (Detalle) y "Contactar" (sheet del integrante) abren el formulario precargado → "¡Solicitud enviada con éxito!" (POST 201) → seguimiento en Contacto › "Mis solicitudes" (editar con PUT 200 y eliminar con DELETE 204). Tests: `FormularioSolicitudViewModelTest`, `ValidadorSolicitudTest`, `VinculacionRepositoryImplTest` | OK |

## Diferenciadores del equipo

| Diferenciador | Evidencia | Estado |
|---|---|---|
| Onboarding **Matchmaking** por perfil | "¿Cuál es tu perfil?" (Empresa / Academia / Sector Público) → recomendaciones en Inicio según el perfil; "Cambiar perfil" en Contacto. Tests: `InicioViewModelTest`, `AppViewModelTest`, `DataStorePreferenciasTest` | OK |
| Navegación relacional (grafo) | Proyecto ↔ integrantes ↔ iniciativas en bottom sheets (ver F3) | OK |
| **Modo Feria con QR** | CameraX + ML Kit (`DecodificacionQrMlKitTest` decodifica el PNG real) e ingreso manual ("CIMUC-P-004" → "¡Proyecto guardado!" + escaneo y favorito sincronizados). La cámara del emulador no encuadra el póster virtual (D6.10) | OK |
