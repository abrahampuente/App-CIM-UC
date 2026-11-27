package cl.uc.cimuce.data.local

import androidx.room.TypeConverter
import cl.uc.cimuce.data.model.PerfilUsuario

/** Los enums simples los guarda Room como texto; las listas de perfiles van como "EMPRESA,ACADEMIA". */
class Converters {

    @TypeConverter
    fun perfilesATexto(perfiles: List<PerfilUsuario>): String = perfiles.joinToString(",") { it.name }

    @TypeConverter
    fun textoAPerfiles(texto: String): List<PerfilUsuario> =
        texto.split(',').filter { it.isNotBlank() }.mapNotNull { nombre ->
            PerfilUsuario.entries.find { it.name == nombre }
        }
}
