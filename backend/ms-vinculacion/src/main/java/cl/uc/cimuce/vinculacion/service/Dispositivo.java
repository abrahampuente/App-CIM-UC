package cl.uc.cimuce.vinculacion.service;

import java.util.Locale;

/** El dispositivoId se guarda siempre en minúsculas para que las búsquedas no dependan del formato. */
final class Dispositivo {

    private Dispositivo() {
    }

    static String normalizar(String dispositivoId) {
        return dispositivoId.trim().toLowerCase(Locale.ROOT);
    }
}
