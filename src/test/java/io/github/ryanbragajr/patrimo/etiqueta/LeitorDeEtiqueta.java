package io.github.ryanbragajr.patrimo.etiqueta;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lê a etiqueta como um leitor de verdade: desenha a etiqueta inteira numa imagem, com os dois símbolos no lugar, e a
 * entrega ao ZXing. Assim o teste também pega um símbolo sem zona livre ou em cima do outro.
 */
public final class LeitorDeEtiqueta {

    private static final int PIXELS_POR_MM = 20;
    private static final int LARGURA = 50 * PIXELS_POR_MM;
    private static final int ALTURA = 30 * PIXELS_POR_MM;

    private static final Pattern SIMBOLO = Pattern.compile("<svg x=\"(\\d+)\" y=\"(\\d+)\" width=\"(\\d+)\" height=\"(\\d+)\" "
            + "viewBox=\"(-?\\d+) (-?\\d+) (\\d+) (\\d+)\"[^>]*><path d=\"([^\"]+)\"");
    private static final Pattern TRACO = Pattern.compile("M(\\d+),(\\d+)h(\\d+)");

    private LeitorDeEtiqueta() {
    }

    public static String qr(String svg) throws Exception {
        return ler(desenhar(svg), BarcodeFormat.QR_CODE);
    }

    static String barras(String svg) throws Exception {
        return ler(desenhar(svg), BarcodeFormat.CODE_128);
    }

    static String ler(int[] pixels, BarcodeFormat formato) throws Exception {
        BinaryBitmap imagem = new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(LARGURA, ALTURA, pixels)));
        return new MultiFormatReader().decode(imagem,
                Map.of(DecodeHintType.POSSIBLE_FORMATS, List.of(formato), DecodeHintType.TRY_HARDER, true)).getText();
    }

    static int[] desenhar(String svg) {
        int[] pixels = new int[LARGURA * ALTURA];
        Arrays.fill(pixels, 0xFFFFFFFF);
        Matcher simbolo = SIMBOLO.matcher(svg);
        while (simbolo.find()) {
            int[] n = new int[8]; // x, y, largura e altura em mm; depois o viewBox, em módulos
            for (int i = 0; i < n.length; i++) {
                n[i] = Integer.parseInt(simbolo.group(i + 1));
            }
            double moduloX = (double) n[2] / n[6];
            double moduloY = (double) n[3] / n[7];
            Matcher traco = TRACO.matcher(simbolo.group(9));
            while (traco.find()) {
                int x = Integer.parseInt(traco.group(1)) - n[4];
                int y = Integer.parseInt(traco.group(2)) - n[5];
                int comprimento = Integer.parseInt(traco.group(3));
                pintar(pixels, 0xFF000000, n[0] + x * moduloX, n[1] + y * moduloY, comprimento * moduloX, moduloY);
            }
        }
        return pixels;
    }

    /** Um retângulo em milímetros: preto para desenhar, branco para estragar a etiqueta. */
    static void pintar(int[] pixels, int cor, double x, double y, double largura, double altura) {
        int de = (int) Math.round(x * PIXELS_POR_MM);
        int ate = (int) Math.round((x + largura) * PIXELS_POR_MM);
        for (int linha = (int) Math.round(y * PIXELS_POR_MM); linha < Math.round((y + altura) * PIXELS_POR_MM); linha++) {
            Arrays.fill(pixels, linha * LARGURA + de, linha * LARGURA + ate, cor);
        }
    }
}
