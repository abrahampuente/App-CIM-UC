package cl.uc.cimuce.catalogo.service;

import cl.uc.cimuce.catalogo.exception.ParametroInvalidoException;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Normaliza texto para comparar sin distinguir mayúsculas ni tildes (igual que la app). */
public final class TextoNormalizado {

    private static final Pattern MARCAS = Pattern.compile("\\p{Mn}+");

    private TextoNormalizado() {
    }

    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String sinTildes = MARCAS.matcher(Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)).replaceAll("");
        return sinTildes.toLowerCase(Locale.ROOT);
    }

    /** Convierte un texto al enum indicado, ignorando mayúsculas; lanza ParametroInvalido si no existe. */
    public static <E extends Enum<E>> E aEnum(Class<E> tipo, String valor, String parametro) {
        String buscado = normalizar(valor).replace(' ', '_');
        for (E constante : tipo.getEnumConstants()) {
            if (constante.name().toLowerCase(Locale.ROOT).equals(buscado)) {
                return constante;
            }
        }
        StringBuilder permitidos = new StringBuilder();
        for (E constante : tipo.getEnumConstants()) {
            permitidos.append(permitidos.isEmpty() ? "" : ", ").append(constante.name());
        }
        throw new ParametroInvalidoException(parametro,
                "El valor '" + valor + "' no es válido para '" + parametro + "'. Valores permitidos: " + permitidos);
    }
}
