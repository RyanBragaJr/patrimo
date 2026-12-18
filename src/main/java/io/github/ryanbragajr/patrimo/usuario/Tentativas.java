package io.github.ryanbragajr.patrimo.usuario;

import io.github.ryanbragajr.patrimo.erro.MuitasTentativasException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * O limite de senhas erradas seguidas, por e-mail. Conta também o e-mail que não existe: se só o de quem tem login fosse
 * limitado, a resposta revelaria quem tem. Por IP não serviria: no Docker, todos chegam com o endereço da rede interna.
 *
 * shortcut: a contagem fica na memória e zera quando o Patrimo reinicia; com mais de um servidor, vira uma tabela no Postgres.
 */
@Component
public class Tentativas {

    private static final int MAXIMO_DE_EMAILS = 10_000;
    private static final int TAMANHO_DO_EMAIL = 160; // o da coluna pessoa.email: um texto maior não é de ninguém

    private static final int LIVRES = 5;
    private static final long ESPERA_MAXIMA = 15;

    private record Registro(int falhas, Instant livreEm) {
    }

    private final Clock relogio;

    // Cheio, esquece quem não tenta há mais tempo: um ataque com e-mails inventados não enche a memória do servidor
    private final Map<String, Registro> porEmail = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Registro> maisAntigo) {
            return size() > MAXIMO_DE_EMAILS;
        }
    };

    Tentativas(Clock relogio) {
        this.relogio = relogio;
    }

    /**
     * Chame ANTES de conferir a senha: a tentativa já entra como errada, e o acerto a apaga. Contando só depois, 50 pedidos
     * no mesmo instante passariam todos juntos, porque nenhum teria errado ainda.
     */
    public synchronized void registrar(String email) {
        Instant agora = relogio.instant();
        Registro antes = porEmail.getOrDefault(chave(email), new Registro(0, agora));
        if (agora.isBefore(antes.livreEm())) {
            throw new MuitasTentativasException(Duration.between(agora, antes.livreEm()));
        }
        int falhas = antes.falhas() + 1;
        porEmail.put(chave(email), new Registro(falhas, agora.plus(espera(falhas))));
    }

    public synchronized void acertou(String email) {
        porEmail.remove(chave(email));
    }

    /** Quanto esperar depois de tantos erros seguidos: nada até o 4º; do 5º em diante, 1, 2, 4, 8 e no máximo 15 minutos. */
    static Duration espera(int falhas) {
        if (falhas < LIVRES) {
            return Duration.ZERO;
        }
        int dobras = Math.min(falhas - LIVRES, 4); // 2^4 já passa do máximo: sem este limite, o número daria a volta
        return Duration.ofMinutes(Math.min(1L << dobras, ESPERA_MAXIMA));
    }

    // O mesmo tratamento do ContaService: "Ana@Empresa.com " e "ana@empresa.com" são a mesma conta
    private static String chave(String email) {
        String limpo = email.strip().toLowerCase(Locale.ROOT);
        return limpo.length() > TAMANHO_DO_EMAIL ? limpo.substring(0, TAMANHO_DO_EMAIL) : limpo;
    }
}
