package io.github.ryanbragajr.patrimo.etiqueta;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.util.Locale;
import java.util.Map;

/** A etiqueta de um item em SVG: o QR com o link e, embaixo, o código para ler a olho. */
final class Etiqueta {

    // A zona livre em volta do QR, em módulos: a norma pede 4, senão a câmera confunde a borda com o fundo
    private static final int MARGEM = 4;
    // Espaço para o código embaixo do QR, em módulos
    private static final int RODAPE = 6;
    // Largura impressa: cabe numa etiqueta pequena e ainda é lida pela câmera de um celular
    private static final double LARGURA_MM = 30;

    private Etiqueta() {
    }

    /** O código vai como texto no SVG sem escape: ele é sempre PAT- e 6 dígitos, sem caractere especial de XML. */
    static String svg(String conteudo, String codigo) {
        BitMatrix qr = codificar(conteudo);
        int lado = qr.getWidth() + 2 * MARGEM;
        int altura = lado + RODAPE;

        // Um único <path>, um quadrado de 1×1 por módulo escuro: fica leve e sem emendas entre os quadrados
        StringBuilder modulos = new StringBuilder();
        for (int y = 0; y < qr.getHeight(); y++) {
            for (int x = 0; x < qr.getWidth(); x++) {
                if (qr.get(x, y)) {
                    modulos.append('M').append(x + MARGEM).append(',').append(y + MARGEM).append("h1v1h-1z");
                }
            }
        }
        // Locale.ROOT: com o Windows em português, o %.2f sairia "34,05" e quebraria o SVG
        return String.format(Locale.ROOT, """
                <svg xmlns="http://www.w3.org/2000/svg" width="%.2fmm" height="%.2fmm" viewBox="0 0 %d %d" shape-rendering="crispEdges">
                <rect width="%d" height="%d" fill="#fff"/>
                <path d="%s" fill="#000"/>
                <text x="%.1f" y="%d" font-family="monospace" font-size="4" text-anchor="middle">%s</text>
                </svg>
                """, LARGURA_MM, LARGURA_MM * altura / lado, lado, altura, lado, altura, modulos,
                lado / 2.0, lado + 3, codigo);
    }

    private static BitMatrix codificar(String conteudo) {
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
