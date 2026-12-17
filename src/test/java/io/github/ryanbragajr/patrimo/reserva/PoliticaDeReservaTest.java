package io.github.ryanbragajr.patrimo.reserva;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** As escolhas do Ryan, nos limites: 3 dias de duração, 30 dias de antecedência e a tolerância de 5 min no passado. */
class PoliticaDeReservaTest {

    private static final Instant AGORA = Instant.parse("2026-12-17T12:00:00Z");

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
            # caso                                | início (min a partir de agora) | duração (min) | erro (vazio = passa)
            dura 3 dias exatos                    | 60    | 4320 |
            dura 3 dias e 1 minuto                | 60    | 4321 | A reserva pode durar no máximo 3 dias.
            começa daqui a 30 dias exatos         | 43200 | 60   |
            começa 1 minuto depois dos 30 dias    | 43201 | 60   | Só dá para reservar com até 30 dias de antecedência.
            começa agora                          | 0     | 60   |
            começou há 5 min (tolerância)         | -5    | 60   |
            começou há 6 min                      | -6    | 60   | O início da reserva não pode estar no passado.
            fim igual ao início                   | 60    | 0    | O fim da reserva precisa ser depois do início.
            fim antes do início                   | 60    | -30  | O fim da reserva precisa ser depois do início.
            """)
    void limites(String caso, long inicioEmMinutos, long duracaoEmMinutos, String erro) {
        Instant inicio = AGORA.plus(Duration.ofMinutes(inicioEmMinutos));
        Instant fim = inicio.plus(Duration.ofMinutes(duracaoEmMinutos));

        if (erro == null) {
            assertThatCode(() -> PoliticaDeReserva.validar(inicio, fim, AGORA)).doesNotThrowAnyException();
        } else {
            assertThatThrownBy(() -> PoliticaDeReserva.validar(inicio, fim, AGORA))
                    .isInstanceOf(RegraVioladaException.class)
                    .hasMessage(erro);
        }
    }
}
