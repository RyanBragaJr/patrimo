package io.github.ryanbragajr.patrimo.seguranca;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

import io.github.ryanbragajr.patrimo.usuario.Papel;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

/**
 * A matriz de permissões: quem pode o quê, num lugar só, como a tabela de status da fase 2.
 * A primeira regra que casar com a requisição decide. A última fecha tudo o que não está aqui: uma rota nova que alguém
 * esquecer de pôr na tabela nasce fechada, e o PermissoesTest falha até alguém decidir quem pode usá-la.
 */
final class Permissoes {

    private static final String GESTOR = Papel.GESTOR.name();
    private static final String COLABORADOR = Papel.COLABORADOR.name();

    private Permissoes() {
    }

    static void aplicar(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry regras) {
        regras
                // Abertas: a documentação, a saúde que o Docker consulta e a página de erro do Spring
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/health/**", "/error")
                .permitAll()
                // Escolha 1 do Ryan: o colaborador consulta o acervo e a agenda...
                .requestMatchers(GET, "/api/ativos", "/api/ativos/{id}", "/api/ativos/disponiveis", "/api/ativos/{id}/agenda",
                        "/api/categorias")
                .hasAnyRole(COLABORADOR, GESTOR)
                // ...cuida do que é seu (/api/eu: quem sou, a senha, as minhas reservas e os meus empréstimos)...
                .requestMatchers("/api/eu/**").hasAnyRole(COLABORADOR, GESTOR)
                // ...e reserva para si. O serviço confere o dono: reserva só para si e cancela só as suas (escolha 2: 403).
                .requestMatchers(POST, "/api/reservas", "/api/reservas/{id}/cancelamento").hasAnyRole(COLABORADOR, GESTOR)
                // O resto da API é do gestor: cadastro, empréstimo, retirada, devolução, conserto, baixa, relatórios, usuários
                .requestMatchers("/api/**").hasRole(GESTOR)
                .anyRequest().denyAll();
    }
}
