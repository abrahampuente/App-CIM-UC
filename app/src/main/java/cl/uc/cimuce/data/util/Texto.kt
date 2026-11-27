package cl.uc.cimuce.data.util

import java.text.Normalizer

private val MARCAS_DIACRITICAS = Regex("\\p{Mn}+")

/** Minúsculas, sin tildes y sin espacios en los extremos: base de la búsqueda local (igual que el backend). */
fun normalizarTexto(texto: String): String =
    Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
        .replace(MARCAS_DIACRITICAS, "")
        .lowercase()
