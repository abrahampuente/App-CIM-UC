package cl.uc.cimuce.catalogo.entity;

/** Valores permitidos para los campos de texto controlados (iguales a los de la app). */
public final class Catalogos {

    /** Expresiones regulares usadas por Bean Validation en los DTOs de entrada. */
    public static final String REGEX_AREA =
            "^(Ingeniería Estructural|Construcción Industrializada|Sustentabilidad|Normalización)$";
    public static final String REGEX_ESTADO = "^(En curso|Finalizado|Publicado)$";
    public static final String REGEX_CODIGO_QR = "^CIMUC-P-\\d{3}$";
    public static final String REGEX_IMAGEN_KEY = "^[a-z0-9_]{1,60}$";

    /** Formato del código QR impreso para la feria. */
    public static final String FORMATO_CODIGO_QR = "CIMUC-P-%03d";

    private Catalogos() {
    }
}
