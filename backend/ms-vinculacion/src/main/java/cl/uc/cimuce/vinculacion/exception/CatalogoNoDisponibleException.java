package cl.uc.cimuce.vinculacion.exception;

/** ms-catalogo no respondió (caído, timeout o error 5xx). Se traduce a HTTP 503. */
public class CatalogoNoDisponibleException extends RuntimeException {

    public static final String MENSAJE = "Servicio de catálogo no disponible";

    public CatalogoNoDisponibleException(Throwable causa) {
        super(MENSAJE, causa);
    }
}
