package io.github.ryanbragajr.patrimo.usuario;

import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Numa instalação nova não há ninguém para dar o primeiro login, então o Patrimo cria o gestor e mostra a senha no log
 * uma vez, como fazem o Spring Boot e o Jenkins. É a única senha que vai para o log; quem entra troca em Minha conta.
 */
@Component
class PrimeiroGestor implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PrimeiroGestor.class);

    private final UsuarioService servico;
    private final String email;

    PrimeiroGestor(UsuarioService servico, @Value("${patrimo.admin.email}") String email) {
        this.servico = servico;
        this.email = email.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public void run(ApplicationArguments argumentos) {
        servico.criarPrimeiroGestor(email).ifPresent(senha -> log.warn(
                "Primeiro acesso: entre com {} e a senha {} . Depois de entrar, troque a senha em Minha conta.", email, senha));
    }
}
