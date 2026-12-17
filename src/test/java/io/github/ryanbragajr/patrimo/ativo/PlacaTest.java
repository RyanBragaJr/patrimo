package io.github.ryanbragajr.patrimo.ativo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PlacaTest {

    @ParameterizedTest
    @ValueSource(strings = {"ABC1D23", "abc1d23", " ABC-1D23 ", "abc 1d23"})
    void limpaEPadronizaAPlacaMercosul(String digitada) {
        assertThat(Placa.normalizar(digitada)).isEqualTo("ABC1D23");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ABC123", "ABC12345", "1BC1D23", "ABCDE23", "ABC1DD3", "ABÇ1D23"})
    void recusaOQueNaoEPlaca(String digitada) {
        assertThatThrownBy(() -> Placa.normalizar(digitada))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessageContaining("Placa inválida");
    }

    // Vale para qualquer combinação das duas escolhas da classe Placa
    @Test
    void placaAntigaSegueAsEscolhas() {
        if (!Placa.ACEITA_PLACA_ANTIGA) {
            assertThatThrownBy(() -> Placa.normalizar("ABC-1234")).isInstanceOf(RegraVioladaException.class);
            return;
        }
        String esperada = Placa.CONVERTE_ANTIGA_PARA_MERCOSUL ? "ABC1C34" : "ABC1234";
        assertThat(Placa.normalizar("abc-1234")).isEqualTo(esperada);
    }

    @ParameterizedTest
    @CsvSource({"ABC1234,ABC1C34", "XYZ9080,XYZ9A80", "MOT0999,MOT0J99"})
    void converteAntigaParaMercosulPelaTabelaOficial(String antiga, String mercosul) {
        assertThat(Placa.paraMercosul(antiga)).isEqualTo(mercosul);
    }
}
