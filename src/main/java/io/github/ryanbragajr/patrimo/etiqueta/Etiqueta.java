package io.github.ryanbragajr.patrimo.etiqueta;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.util.Locale;
import java.util.Map;

/**
 * A etiqueta de um item em SVG, com 50 × 30 mm. São três jeitos de chegar ao mesmo item, a pedido do Ryan (18/12/2026):
 * o código de barras para o leitor USB do gestor, o QR com o link para a câmera do celular, e o código em letra grande,
 * para digitar na busca quando a etiqueta estiver estragada demais para os dois.
 */
final class Etiqueta {

    // A zona livre em volta de cada símbolo, em módulos, que a norma de cada um pede: sem ela, o leitor confunde a borda
    // com o fundo. O viewBox a acrescenta, e o símbolo ocupa a caixa inteira.
    private static final int MARGEM_DO_QR = 4;
    private static final int MARGEM_DAS_BARRAS = 10;

    private Etiqueta() {
    }

    /** O código vai como texto no SVG sem escape: ele é sempre PAT- e 6 dígitos, sem caractere especial de XML. */
    static String svg(String link, String codigo) {
        int numero = codigo.indexOf('-') + 1;
        return """
                <svg xmlns="http://www.w3.org/2000/svg" width="50mm" height="30mm" viewBox="0 0 50 30" shape-rendering="crispEdges">
                <title>%s</title>
                <rect width="50" height="30" fill="#fff"/>
                <svg x="0" y="1" width="50" height="9" %s</svg>
                <svg x="0" y="10" width="20" height="20" %s</svg>
                <g font-family="monospace" font-weight="bold" font-size="7.5" text-anchor="middle">
                <text x="35" y="18.5">%s</text>
                <text x="35" y="26.5">%s</text>
                </g>
                </svg>
                """.formatted(codigo, simbolo(barras(codigo), MARGEM_DAS_BARRAS, 0),
                simbolo(qr(link), MARGEM_DO_QR, MARGEM_DO_QR), codigo.substring(0, numero), codigo.substring(numero));
    }

    /** Um único path, com um retângulo por sequência de módulos escuros na linha: fica leve e sem emendas. */
    private static String simbolo(BitMatrix modulos, int margemX, int margemY) {
        StringBuilder tracos = new StringBuilder();
        for (int y = 0; y < modulos.getHeight(); y++) {
            for (int x = 0; x < modulos.getWidth(); x++) {
                int inicio = x;
                while (x < modulos.getWidth() && modulos.get(x, y)) {
                    x++;
                }
                if (x > inicio) {
                    tracos.append('M').append(inicio).append(',').append(y)
                            .append('h').append(x - inicio).append("v1h-").append(x - inicio).append('z');
                }
            }
        }
        // Locale.ROOT: os números do SVG não seguem o idioma do computador.
        // "none": as barras têm 1 módulo de altura, e a caixa as estica
        return String.format(Locale.ROOT, "viewBox=\"%d %d %d %d\" preserveAspectRatio=\"none\"><path d=\"%s\"/>",
                -margemX, -margemY, modulos.getWidth() + 2 * margemX, modulos.getHeight() + 2 * margemY, tracos);
    }

    /** Code 128: o que qualquer leitor USB lê; ele "digita" o código e o Enter na busca do Patrimo. */
    private static BitMatrix barras(String codigo) {
        return new Code128Writer().encode(codigo, BarcodeFormat.CODE_128, 0, 1, Map.of(EncodeHintType.MARGIN, 0));
    }

    private static BitMatrix qr(String conteudo) {
        // Nível Q: o QR ainda é lido com 25% dele estragado, e a etiqueta fica colada num item que arranha.
        // Tamanho 0 e margem 0: o ZXing devolve 1 ponto por módulo, e a margem quem põe é o SVG.
        Map<EncodeHintType, Object> opcoes = Map.of(
                EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.Q,
                EncodeHintType.MARGIN, 0,
                EncodeHintType.CHARACTER_SET, "UTF-8");
        try {
            return new QRCodeWriter().encode(conteudo, BarcodeFormat.QR_CODE, 0, 0, opcoes);
        } catch (WriterException erro) {
            // Só acontece com um conteúdo grande demais para um QR, e o link da etiqueta tem algumas dezenas de letras
            throw new IllegalStateException("Não deu para gerar o QR de " + conteudo, erro);
        }
    }
}
