package io.github.ryanbragajr.patrimo.usuario;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Sem internet: um servidor de mentira responde no lugar do Have I Been Pwned. */
class SenhasVazadasTest {

    private static final String SENHA = "minha senha vazada";

    private MockRestServiceServer lista;
    private SenhasVazadas vazadas;
    private String comeco;
    private String resto;

    @BeforeEach
    void montar() throws Exception {
        RestClient.Builder cliente = RestClient.builder();
        lista = MockRestServiceServer.bindTo(cliente).build();
        vazadas = new SenhasVazadas(cliente);
        String hash = HexFormat.of().withUpperCase()
                .formatHex(MessageDigest.getInstance("SHA-1").digest(SENHA.getBytes(StandardCharsets.UTF_8)));
        comeco = hash.substring(0, 5);
        resto = hash.substring(5);
    }

    // O endereço exato é parte do teste: só 5 caracteres do hash saem daqui, nunca a senha nem o hash inteiro
    private String endereco() {
        return "https://api.pwnedpasswords.com/range/" + comeco;
    }

    @Test
    void recusaASenhaQueEstaNaLista() {
        lista.expect(requestTo(endereco()))
                .andRespond(withSuccess("0018A45C4D1DEF81644B54AB7F969B88D65:3\r\n" + resto + ":42", MediaType.TEXT_PLAIN));

        assertThatThrownBy(() -> vazadas.recusarVazada(SENHA))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessage("Esta senha já apareceu em vazamentos na internet. Escolha outra.");
        lista.verify();
    }

    @Test
    void aceitaASenhaQueNaoEstaNaLista() {
        lista.expect(requestTo(endereco()))
                .andRespond(withSuccess("0018A45C4D1DEF81644B54AB7F969B88D65:3", MediaType.TEXT_PLAIN));

        assertThatCode(() -> vazadas.recusarVazada(SENHA)).doesNotThrowAnyException();
        lista.verify();
    }

    @Test
    void comAListaForaDoArATrocaDeSenhaSegue() {
        lista.expect(requestTo(endereco())).andRespond(withServerError());
        assertThatCode(() -> vazadas.recusarVazada(SENHA)).doesNotThrowAnyException();

        lista.reset();
        lista.expect(requestTo(endereco())).andRespond(withException(new SocketTimeoutException("sem internet")));
        assertThatCode(() -> vazadas.recusarVazada(SENHA)).doesNotThrowAnyException();
        lista.verify();
    }
}
