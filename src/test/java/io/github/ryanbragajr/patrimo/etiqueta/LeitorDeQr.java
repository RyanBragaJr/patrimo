package io.github.ryanbragajr.patrimo.etiqueta;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lê a etiqueta como uma câmera: desenha os módulos do SVG numa imagem e entrega ao leitor do próprio ZXing. */
public final class LeitorDeQr {

    private static final Pattern CAIXA = Pattern.compile("viewBox=\"0 0 (\\d+) (\\d+)\"");
    private static final Pattern MODULO = Pattern.compile("M(\\d+),(\\d+)h1v1h-1z");
    private static final int PIXELS_POR_MODULO = 4;

    private LeitorDeQr() {
    }

    public static String ler(String svg) throws Exception {
        Matcher caixa = CAIXA.matcher(svg);
        if (!caixa.find()) {
            throw new IllegalArgumentException("SVG sem viewBox: " + svg);
        }
        int largura = Integer.parseInt(caixa.group(1)) * PIXELS_POR_MODULO;
        int altura = Integer.parseInt(caixa.group(2)) * PIXELS_POR_MODULO;
        int[] pixels = new int[largura * altura];
        Arrays.fill(pixels, 0xFFFFFFFF);

        Matcher modulo = MODULO.matcher(svg);
        while (modulo.find()) {
            int x0 = Integer.parseInt(modulo.group(1)) * PIXELS_POR_MODULO;
            int y0 = Integer.parseInt(modulo.group(2)) * PIXELS_POR_MODULO;
            for (int y = y0; y < y0 + PIXELS_POR_MODULO; y++) {
                Arrays.fill(pixels, y * largura + x0, y * largura + x0 + PIXELS_POR_MODULO, 0xFF000000);
            }
        }
        RGBLuminanceSource imagem = new RGBLuminanceSource(largura, altura, pixels);
        return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(imagem))).getText();
    }
}
