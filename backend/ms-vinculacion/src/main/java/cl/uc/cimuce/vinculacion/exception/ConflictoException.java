package cl.uc.cimuce.vinculacion.exception;

/** Se traduce a HTTP 409 (favorito duplicado, solicitud ya respondida). */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
