package cl.uc.cimuce.data.local

import androidx.room.TypeConverter
import cl.uc.cimuce.data.model.PerfilUsuario
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** Los enums simples los guarda Room como texto; las listas de perfiles van como "EMPRESA,ACADEMIA". */
class Converters {

    private companion object {
        val SERIALIZADOR_MAPA = MapSerializer(String.serializer(), String.serializer())
    }

    @TypeConverter
    fun perfilesATexto(perfiles: List<PerfilUsuario>): String = perfiles.joinToString(",") { it.name }

    @TypeConverter
    fun mapaATexto(mapa: Map<String, String>): String = Json.encodeToString(SERIALIZADOR_MAPA, mapa)

    @TypeConverter
    fun textoAMapa(texto: String): Map<String, String> =
        runCatching { Json.decodeFromString(SERIALIZADOR_MAPA, texto) }.getOrDefault(emptyMap())

    @TypeConverter
    fun textoAPerfiles(texto: String): List<PerfilUsuario> =
        texto.split(',').filter { it.isNotBlank() }.mapNotNull { nombre ->
            PerfilUsuario.entries.find { it.name == nombre }
        }
}
