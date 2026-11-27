package cl.uc.cimuce.data.mapper

import cl.uc.cimuce.data.local.entity.IntegranteEntity
import cl.uc.cimuce.data.local.entity.NovedadEntity
import cl.uc.cimuce.data.local.entity.ProyectoEntity
import cl.uc.cimuce.data.local.entity.ProyectoIntegranteEntity
import cl.uc.cimuce.data.model.Integrante
import cl.uc.cimuce.data.model.Novedad
import cl.uc.cimuce.data.model.PerfilUsuario
import cl.uc.cimuce.data.model.Proyecto
import cl.uc.cimuce.data.model.ProyectoIntegrante
import cl.uc.cimuce.data.model.TipoContenido
import cl.uc.cimuce.data.remote.dto.IntegranteDto
import cl.uc.cimuce.data.remote.dto.NovedadDto
import cl.uc.cimuce.data.remote.dto.ProyectoDto
import cl.uc.cimuce.data.util.normalizarTexto

// ---------- DTO → Entity ----------

/** Devuelve null si el tipo no es conocido por esta versión de la app (se omite en vez de fallar). */
fun ProyectoDto.aEntity(): ProyectoEntity? {
    val tipo = TipoContenido.entries.find { it.name == tipoContenido } ?: return null
    return ProyectoEntity(
        idProyecto = idProyecto.toInt(),
        titulo = titulo,
        descripcionBreve = descripcionBreve,
        descripcionDetallada = descripcionDetallada,
        tipoContenido = tipo,
        areaTematica = areaTematica,
        anoEjecucion = anoEjecucion,
        estadoProyecto = estadoProyecto,
        imagenKey = imagenKey,
        codigoQr = codigoQr,
        perfilesAfines = perfilesAfines.mapNotNull { p -> PerfilUsuario.entries.find { it.name == p } },
        textoBusqueda = textoBusqueda(titulo, areaTematica, descripcionBreve, descripcionDetallada)
    )
}

fun IntegranteDto.aEntity() = IntegranteEntity(
    idIntegrante = idIntegrante.toInt(),
    nombreCompleto = nombreCompleto,
    nombreCorto = nombreCorto,
    rolCargo = rolCargo,
    organizacionAsociada = organizacionAsociada
)

fun NovedadDto.aEntity() = NovedadEntity(
    idNovedad = idNovedad.toInt(),
    titulo = titulo,
    resumen = resumen,
    fecha = fecha,
    imagenKey = imagenKey
)

/** Separador que una búsqueda de una sola línea nunca contiene: evita coincidencias entre campos. */
fun textoBusqueda(vararg campos: String): String = campos.joinToString("\n") { normalizarTexto(it) }

// ---------- Entity → dominio (los modelos de data/model no cambian: la UI sigue igual) ----------

fun ProyectoEntity.aDominio() = Proyecto(
    idProyecto = idProyecto,
    titulo = titulo,
    descripcionBreve = descripcionBreve,
    descripcionDetallada = descripcionDetallada,
    tipoContenido = tipoContenido,
    areaTematica = areaTematica,
    anoEjecucion = anoEjecucion,
    estadoProyecto = estadoProyecto,
    urlImagen = imagenKey,
    imagenRes = ImagenesLocales.drawable(imagenKey),
    perfilesAfines = perfilesAfines,
    codigoQr = codigoQr
)

fun IntegranteEntity.aDominio() = Integrante(
    idIntegrante = idIntegrante,
    nombreCompleto = nombreCompleto,
    nombreCorto = nombreCorto,
    rolCargo = rolCargo,
    organizacionAsociada = organizacionAsociada
)

fun NovedadEntity.aDominio() = Novedad(
    idNovedad = idNovedad,
    titulo = titulo,
    resumen = resumen,
    fecha = fecha,
    imagen = ImagenesLocales.drawable(imagenKey)
)

// ---------- dominio (SeedLocal) → Entity, para el respaldo offline ----------

fun Proyecto.aEntity() = ProyectoEntity(
    idProyecto = idProyecto,
    titulo = titulo,
    descripcionBreve = descripcionBreve,
    descripcionDetallada = descripcionDetallada,
    tipoContenido = tipoContenido,
    areaTematica = areaTematica,
    anoEjecucion = anoEjecucion,
    estadoProyecto = estadoProyecto,
    imagenKey = urlImagen,
    codigoQr = codigoQr,
    perfilesAfines = perfilesAfines,
    textoBusqueda = textoBusqueda(titulo, areaTematica, descripcionBreve, descripcionDetallada)
)

fun Integrante.aEntity() = IntegranteEntity(idIntegrante, nombreCompleto, nombreCorto, rolCargo, organizacionAsociada)

fun Novedad.aEntity() = NovedadEntity(idNovedad, titulo, resumen, fecha, ImagenesLocales.clave(imagen))

/** El orden de las relaciones del seed define el orden del equipo dentro de cada proyecto. */
fun List<ProyectoIntegrante>.aEntities(): List<ProyectoIntegranteEntity> =
    groupBy { it.idProyecto }.flatMap { (idProyecto, relaciones) ->
        relaciones.sortedBy { it.idRelacion }.mapIndexed { orden, r -> ProyectoIntegranteEntity(idProyecto, r.idIntegrante, orden) }
    }
