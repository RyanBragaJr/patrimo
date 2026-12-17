package io.github.ryanbragajr.patrimo.reserva;

import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import java.time.Duration;
import java.time.Instant;

/**
 * A política de reserva: os limites de tempo que toda reserva respeita.
 * Os três valores são escolhas do Ryan (17/12/2026); quebrar um deles dá 422.
 */
final class PoliticaDeReserva {

    // Escolha 1 do Ryan: cobre uma viagem a outra cidade, sem alguém segurar o item a semana toda
    static final Duration DURACAO_MAXIMA = Duration.ofDays(3);

    // Escolha 2 do Ryan: dá para planejar o mês, sem ninguém travar o carro para daqui a meio ano
    static final Duration ANTECEDENCIA_MAXIMA = Duration.ofDays(30);

    // Escolha 3 do Ryan: tempo de abastecer ou limpar. Vai gravada na reserva (bloqueado_ate), e o banco a respeita
    static final Duration FOLGA = Duration.ofMinutes(30);

    // Quem reserva "agora" manda um horário que já passou alguns segundos quando o pedido chega
    static final Duration TOLERANCIA_NO_PASSADO = Duration.ofMinutes(5);

    private PoliticaDeReserva() {
    }

    static void validar(Instant inicio, Instant fim, Instant agora) {
        if (!fim.isAfter(inicio)) {
            throw new RegraVioladaException("O fim da reserva precisa ser depois do início.");
        }
        if (inicio.isBefore(agora.minus(TOLERANCIA_NO_PASSADO))) {
            throw new RegraVioladaException("O início da reserva não pode estar no passado.");
        }
        if (inicio.isAfter(agora.plus(ANTECEDENCIA_MAXIMA))) {
            throw new RegraVioladaException(
                    "Só dá para reservar com até " + ANTECEDENCIA_MAXIMA.toDays() + " dias de antecedência.");
        }
        if (Duration.between(inicio, fim).compareTo(DURACAO_MAXIMA) > 0) {
            throw new RegraVioladaException("A reserva pode durar no máximo " + DURACAO_MAXIMA.toDays() + " dias.");
        }
    }
}
