package cl.uc.cimuce.catalogo.exception;

/** Parámetro de consulta con un valor no permitido; se traduce a HTTP 400. */
public class ParametroInvalidoException extends RuntimeException {

    private final String parametro;

    public ParametroInvalidoException(String parametro, String mensaje) {
        super(mensaje);
        this.parametro = parametro;
    }

    public String getParametro() {
        return parametro;
    }
}
