package cl.uc.cimuce.catalogo.service;

import cl.uc.cimuce.catalogo.entity.PerfilUsuario;
import cl.uc.cimuce.catalogo.exception.ParametroInvalidoException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TextoNormalizadoTest {

    @Test
    void quitaTildesMayusculasYEspacios() {
        assertThat(TextoNormalizado.normalizar("  Construcción ÍNDUSTRIALIZADA ")).isEqualTo("construccion industrializada");
        assertThat(TextoNormalizado.normalizar(null)).isEmpty();
    }

    @Test
    void convierteAEnum() {
        assertThat(TextoNormalizado.aEnum(PerfilUsuario.class, "Sector Público", "perfil"))
                .isEqualTo(PerfilUsuario.SECTOR_PUBLICO);
        assertThatThrownBy(() -> TextoNormalizado.aEnum(PerfilUsuario.class, "otro", "perfil"))
                .isInstanceOf(ParametroInvalidoException.class)
                .hasMessageContaining("EMPRESA, ACADEMIA, SECTOR_PUBLICO");
    }
}
