package io.github.ryanbragajr.patrimo.etiqueta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.ReaderException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EtiquetaTest {

    private static final int BRANCO = 0xFFFFFFFF;

    // Não basta existir um SVG: os dois símbolos precisam ser lidos de volta, na mesma etiqueta
    @ParameterizedTest
    @ValueSource(strings = {
            "http://localhost:8093/a/PAT-000123",
            "https://patrimo.empresa-de-exemplo.com.br/a/PAT-999999"})
    void oQrDaOLinkEAsBarrasDaoOCodigo(String link) throws Exception {
        String codigo = link.substring(link.lastIndexOf('/') + 1);
        String svg = Etiqueta.svg(link, codigo);

        assertThat(LeitorDeEtiqueta.qr(svg)).isEqualTo(link);
        assertThat(LeitorDeEtiqueta.barras(svg)).isEqualTo(codigo);
    }

    // A dúvida do Ryan que criou a etiqueta nova: e se ela estragar? Cada símbolo aguenta um estrago diferente.
    @Test
    void arranhadaAindaEhLida() throws Exception {
        int[] pixels = LeitorDeEtiqueta.desenhar(Etiqueta.svg("http://localhost:8093/a/PAT-000123", "PAT-000123"));
        LeitorDeEtiqueta.pintar(pixels, BRANCO, 14, 24, 6, 6); // o canto de baixo do QR, o único sem quadrado de posição
        LeitorDeEtiqueta.pintar(pixels, BRANCO, 0, 1, 50, 6);  // dois terços da altura das barras, de ponta a ponta

        assertThat(LeitorDeEtiqueta.ler(pixels, BarcodeFormat.QR_CODE)).isEqualTo("http://localhost:8093/a/PAT-000123");
        assertThat(LeitorDeEtiqueta.ler(pixels, BarcodeFormat.CODE_128)).isEqualTo("PAT-000123");
    }

    // O estrago que as barras não aguentam: um risco de cima a baixo. O Code 128 percebe a falta, mas não a refaz.
    @Test
    void comUmRiscoDeCimaABaixoNasBarrasOQrAindaServe() throws Exception {
        int[] pixels = LeitorDeEtiqueta.desenhar(Etiqueta.svg("http://localhost:8093/a/PAT-000123", "PAT-000123"));
        LeitorDeEtiqueta.pintar(pixels, BRANCO, 25, 1, 1, 9);

        assertThatThrownBy(() -> LeitorDeEtiqueta.ler(pixels, BarcodeFormat.CODE_128)).isInstanceOf(ReaderException.class);
        assertThat(LeitorDeEtiqueta.ler(pixels, BarcodeFormat.QR_CODE)).isEqualTo("http://localhost:8093/a/PAT-000123");
    }

    @Test
    void temTamanhoDeImpressaoEOCodigoParaDigitar() {
        String svg = Etiqueta.svg("http://localhost:8093/a/PAT-000123", "PAT-000123");

        assertThat(svg).contains("width=\"50mm\" height=\"30mm\"").contains(">PAT-</text>").contains(">000123</text>");
    }
}
