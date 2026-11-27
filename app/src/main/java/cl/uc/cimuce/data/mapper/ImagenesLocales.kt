package cl.uc.cimuce.data.mapper

import androidx.annotation.DrawableRes
import cl.uc.cimuce.R

/** Las imágenes siguen siendo locales: el backend envía una imagenKey ("img_madera_3") que se mapea al drawable. */
object ImagenesLocales {

    private val porClave = mapOf(
        "img_madera_1" to R.drawable.img_madera_1,
        "img_madera_2" to R.drawable.img_madera_2,
        "img_madera_3" to R.drawable.img_madera_3,
        "img_madera_4" to R.drawable.img_madera_4,
        "img_madera_5" to R.drawable.img_madera_5,
        "img_madera_6" to R.drawable.img_madera_6
    )
    private val porDrawable = porClave.entries.associate { (clave, res) -> res to clave }

    const val CLAVE_POR_DEFECTO = "img_madera_1"

    /** Una clave desconocida (p. ej. un ítem creado en el backend con otra imagen) usa la imagen por defecto. */
    @DrawableRes
    fun drawable(imagenKey: String): Int = porClave[imagenKey] ?: R.drawable.img_madera_1

    fun clave(@DrawableRes drawable: Int): String = porDrawable[drawable] ?: CLAVE_POR_DEFECTO
}
