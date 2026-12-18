package io.github.ryanbragajr.patrimo.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.ryanbragajr.patrimo.erro.MuitasTentativasException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TentativasTest {

    /** Um relógio que só anda quando o teste manda. */
    private static final class Relogio extends Clock {

        private Instant agora = Instant.parse("2026-12-18T12:00:00Z");

        void passar(Duration tempo) {
            agora = agora.plus(tempo);
        }

        @Override
        public Instant instant() {
            return agora;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }
    }

    private final Relogio relogio = new Relogio();
    private final Tentativas tentativas = new Tentativas(relogio);

    private void errar(String email, int vezes) {
        for (int i = 0; i < vezes; i++) {
            tentativas.registrar(email);
        }
    }

    @ParameterizedTest
    @CsvSource({"1,0", "4,0", "5,1", "6,2", "7,4", "8,8", "9,15", "10,15", "69,15", "2147483647,15"}) // 69: 2^64 daria a volta
    void aEsperaDobraAteOMaximo(int falhas, long minutos) {
        assertThat(Tentativas.espera(falhas)).isEqualTo(Duration.ofMinutes(minutos));
    }

    @Test
    void depoisDoQuintoErroAProximaEsperaUmMinuto() {
        errar("ana@empresa.com", 5);

        assertThatThrownBy(() -> tentativas.registrar("ana@empresa.com"))
                .isInstanceOfSatisfying(MuitasTentativasException.class, erro -> assertThat(erro.getSegundos()).isEqualTo(60))
                .hasMessage("Muitas tentativas. Espere 1 minuto e tente de novo.");

        relogio.passar(Duration.ofSeconds(59));
        assertThatThrownBy(() -> tentativas.registrar("ana@empresa.com")).isInstanceOf(MuitasTentativasException.class);

        relogio.passar(Duration.ofSeconds(1));
        assertThatCode(() -> tentativas.registrar("ana@empresa.com")).doesNotThrowAnyException();
        // O sexto erro já custa o dobro
        assertThatThrownBy(() -> tentativas.registrar("ana@empresa.com")).hasMessageContaining("Espere 2 minutos");
    }

    @Test
    void insistirDuranteAEsperaNaoAAumenta() {
        errar("ana@empresa.com", 5);
        for (int i = 0; i < 30; i++) {
            assertThatThrownBy(() -> tentativas.registrar("ana@empresa.com")).hasMessageContaining("Espere 1 minuto ");
        }
    }

    @Test
    void acertarZeraAConta() {
        errar("ana@empresa.com", 4);
        tentativas.acertou("ana@empresa.com");

        assertThatCode(() -> errar("ana@empresa.com", 5)).doesNotThrowAnyException();
    }

    @Test
    void cadaEmailTemASuaContaSemDiferencaDeCaixaOuEspaco() {
        errar("ana@empresa.com", 5);

        assertThatThrownBy(() -> tentativas.registrar(" Ana@Empresa.COM ")).isInstanceOf(MuitasTentativasException.class);
        assertThatCode(() -> tentativas.registrar("bruno@empresa.com")).doesNotThrowAnyException();
    }

    @Test
    void umAtaqueComEmailsInventadosNaoEncheAMemoria() {
        errar("primeiro@empresa.com", 5);
        for (int i = 0; i < 10_000; i++) {
            tentativas.registrar(i + "@inventado.com");
        }
        // Com 10 mil outros no lugar, o primeiro foi esquecido: é o preço de a lista ter um teto
        assertThatCode(() -> tentativas.registrar("primeiro@empresa.com")).doesNotThrowAnyException();

        // Um "e-mail" gigante ocupa só os 160 primeiros caracteres
        errar("a".repeat(1_000_000), 5);
        assertThatThrownBy(() -> tentativas.registrar("a".repeat(160))).isInstanceOf(MuitasTentativasException.class);
    }
}
