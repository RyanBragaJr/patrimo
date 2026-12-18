package io.github.ryanbragajr.patrimo.usuario;

import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.web.authentication.password.HaveIBeenPwnedRestApiPasswordChecker;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Recusa a senha nova que já apareceu em vazamentos, como pede a NIST, pela lista do Have I Been Pwned. Só os 5 primeiros
 * caracteres do hash saem do servidor: a resposta traz centenas de hashes com esse começo, e a comparação é feita aqui.
 * Sem internet, o verificador do Spring registra o erro no log e deixa passar: a troca de senha não depende de terceiros.
 *
 * O verificador não é um @Bean de propósito: o Spring Security passaria a usá-lo em todo login, com uma consulta à
 * internet em cada um, e barraria com "senha incorreta" quem já tem conta.
 */
@Component
public class SenhasVazadas {

    private static final String LISTA = "https://api.pwnedpasswords.com/range/";
    private static final Duration LIMITE = Duration.ofSeconds(2);

    private final HaveIBeenPwnedRestApiPasswordChecker verificador = new HaveIBeenPwnedRestApiPasswordChecker();

    @Autowired
    SenhasVazadas() {
        this(RestClient.builder().requestFactory(comLimiteDeTempo()));
    }

    SenhasVazadas(RestClient.Builder cliente) {
        verificador.setRestClient(cliente.baseUrl(LISTA).build());
    }

    public void recusarVazada(String senha) {
        if (verificador.check(senha).isCompromised()) {
            throw new RegraVioladaException("Esta senha já apareceu em vazamentos na internet. Escolha outra.");
        }
    }

    private static ClientHttpRequestFactory comLimiteDeTempo() {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(LIMITE);
        fabrica.setReadTimeout(LIMITE);
        return fabrica;
    }
}
