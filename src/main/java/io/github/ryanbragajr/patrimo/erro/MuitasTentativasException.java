package io.github.ryanbragajr.patrimo.erro;

import java.time.Duration;

/** Vira 429: senhas erradas demais em seguida. Diz quanto falta para poder tentar de novo. */
public class MuitasTentativasException extends RuntimeException {

    private final long segundos;

    public MuitasTentativasException(Duration espera) {
        super("Muitas tentativas. Espere " + minutos(espera) + " e tente de novo.");
        this.segundos = arredondarParaCima(espera.toMillis(), 1_000);
    }

    public long getSegundos() {
        return segundos;
    }

    private static String minutos(Duration espera) {
        long minutos = arredondarParaCima(espera.toMillis(), 60_000);
        return minutos == 1 ? "1 minuto" : minutos + " minutos";
    }

    // Para cima: quem esperar exatamente o que a mensagem diz nunca chega cedo demais
    private static long arredondarParaCima(long valor, long unidade) {
        return Math.max(1, Math.ceilDiv(valor, unidade));
    }
}
