package io.github.ryanbragajr.patrimo.etiqueta;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EtiquetaTest {

    // Não basta existir um SVG: o QR precisa ser lido de volta e dar o link certo
    @ParameterizedTest
    @ValueSource(strings = {
            "http://localhost:8093/a/PAT-000123",
            "https://patrimo.empresa-de-exemplo.com.br/a/PAT-999999"})
    void oQrEhLidoDeVoltaComOLink(String link) throws Exception {
        String svg = Etiqueta.svg(link, link.substring(link.lastIndexOf('/') + 1));

        assertThat(LeitorDeQr.ler(svg)).isEqualTo(link);
    }

    @Test
    void temTamanhoDeImpressaoEOCodigoParaLerAOlho() {
        String svg = Etiqueta.svg("http://localhost:8093/a/PAT-000123", "PAT-000123");

        assertThat(svg).contains("width=\"30.00mm\"").contains(">PAT-000123</text>");
    }

    @Test
    void comOComputadorEmPortuguesOsNumerosDoSvgContinuamComPonto() {
        Locale antes = Locale.getDefault();
        try {
            Locale.setDefault(Locale.of("pt", "BR"));
            String svg = Etiqueta.svg("http://localhost:8093/a/PAT-000123", "PAT-000123");

            // Com vírgula ("34,05mm"), o navegador ignoraria o tamanho
            assertThat(svg).containsPattern("height=\"\\d+\\.\\d{2}mm\"").doesNotContainPattern("\\d,\\d+mm");
        } finally {
            Locale.setDefault(antes);
        }
    }
}
