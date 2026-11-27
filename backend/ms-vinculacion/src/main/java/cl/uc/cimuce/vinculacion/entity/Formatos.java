package cl.uc.cimuce.vinculacion.entity;

/** Expresiones regulares compartidas por los DTOs y los parámetros de los controllers. */
public final class Formatos {

    /** UUID canónico (8-4-4-4-12 hexadecimal), generado una sola vez por la app. */
    public static final String REGEX_UUID =
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$";
    public static final String MENSAJE_UUID = "debe ser un UUID válido (xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx)";

    /** Código impreso en los QR de la feria, sin distinguir mayúsculas. */
    public static final String REGEX_CODIGO_QR = "^(?i)CIMUC-P-\\d{3}$";
    public static final String MENSAJE_CODIGO_QR = "debe tener el formato CIMUC-P-000";

    /** Email con dominio y extensión (más estricto que @Email por defecto, que acepta "a@b"). */
    public static final String REGEX_EMAIL = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$";

    private Formatos() {
    }
}
