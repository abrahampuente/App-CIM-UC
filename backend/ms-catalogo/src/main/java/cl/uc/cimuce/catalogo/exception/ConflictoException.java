package cl.uc.cimuce.catalogo.exception;

/** Se traduce a HTTP 409 (por ejemplo, código QR duplicado). */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
