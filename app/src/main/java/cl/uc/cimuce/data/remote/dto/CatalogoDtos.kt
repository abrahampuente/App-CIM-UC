package cl.uc.cimuce.data.remote.dto

import kotlinx.serialization.Serializable

/*
 * DTOs de ms-catalogo. Los nombres calzan 1:1 con los records Java del backend
 * (ProyectoResponse, ProyectoRequest, IntegranteResponse, NovedadResponse) y con /v3/api-docs.
 * Los enums viajan como String para no fallar si el backend agrega valores.
 */

@Serializable
data class ProyectoDto(
    val idProyecto: Long,
    val titulo: String,
    val descripcionBreve: String,
    val descripcionDetallada: String,
    val tipoContenido: String,
    val areaTematica: String,
    val anoEjecucion: Int,
    val estadoProyecto: String,
    val imagenKey: String,
    val codigoQr: String? = null,
    val perfilesAfines: List<String> = emptyList()
)

@Serializable
data class ProyectoRequestDto(
    val titulo: String,
    val descripcionBreve: String,
    val descripcionDetallada: String,
    val tipoContenido: String,
    val areaTematica: String,
    val anoEjecucion: Int,
    val estadoProyecto: String,
    val imagenKey: String,
    val codigoQr: String? = null,
    val perfilesAfines: List<String>
)

@Serializable
data class IntegranteDto(
    val idIntegrante: Long,
    val nombreCompleto: String,
    val nombreCorto: String,
    val rolCargo: String,
    val organizacionAsociada: String
)

/** Fila de GET /api/v1/proyectos-integrantes (RelacionResponse): orden = posición dentro del equipo. */
@Serializable
data class RelacionDto(
    val idProyecto: Long,
    val idIntegrante: Long,
    val orden: Int
)

@Serializable
data class NovedadDto(
    val idNovedad: Long,
    val titulo: String,
    val resumen: String,
    val fecha: String,
    val imagenKey: String
)
