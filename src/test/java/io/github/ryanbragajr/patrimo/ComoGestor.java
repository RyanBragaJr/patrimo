package io.github.ryanbragajr.patrimo;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import io.github.ryanbragajr.patrimo.usuario.Conta;
import io.github.ryanbragajr.patrimo.usuario.Papel;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;

/**
 * Os testes das regras do negócio rodam como um gestor, que pode tudo, e com o token de CSRF: eles testam o empréstimo,
 * a reserva e a baixa, não o login. Quem pode o quê tem testes próprios (PermissoesTest, LoginTest), sem este atalho.
 */
@TestConfiguration(proxyBeanMethods = false)
public class ComoGestor {

    public static final Conta GESTOR = new Conta(0L, "gestor@teste.local", "sem-senha", Papel.GESTOR);

    @Bean
    MockMvcBuilderCustomizer comoGestor() {
        return mvc -> mvc.defaultRequest(get("/").with(user(GESTOR)).with(csrf()));
    }
}
