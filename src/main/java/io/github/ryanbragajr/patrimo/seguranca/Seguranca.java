package io.github.ryanbragajr.patrimo.seguranca;

import io.github.ryanbragajr.patrimo.erro.MuitasTentativasException;
import io.github.ryanbragajr.patrimo.usuario.Tentativas;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Objects;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Login por sessão, com o formLogin do próprio Spring Security: ele já troca o id da sessão no login (contra session
 * fixation), troca o token de CSRF e grava a sessão. Só as respostas mudam: 204 e 401 em vez de redirecionar para uma página.
 */
@Configuration
class Seguranca {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, SessionRegistry sessoes, Tentativas tentativas,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver tratador) throws Exception {
        RequestMatcher login = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/login");
        // Os erros dos filtros vão para o mesmo TratadorDeErros do resto da API: 401, 403 e 429 saem como ProblemDetail
        http.authorizeHttpRequests(Permissoes::aplicar)
                // Antes de o formLogin conferir a senha: a tentativa já conta, e quem errou demais para aqui com 429
                .addFilterBefore((pedido, resposta, cadeia) -> {
                    if (login.matches((HttpServletRequest) pedido)) {
                        try {
                            tentativas.registrar(Objects.requireNonNullElse(pedido.getParameter("email"), ""));
                        } catch (MuitasTentativasException erro) {
                            tratador.resolveException((HttpServletRequest) pedido, (HttpServletResponse) resposta, null, erro);
                            return;
                        }
                    }
                    cadeia.doFilter(pedido, resposta);
                }, UsernamePasswordAuthenticationFilter.class)
                // Sem limite de sessões (-1): o registro serve para achar as de uma pessoa e derrubá-las (usuario/Sessoes)
                // shortcut: as sessões ficam na memória do servidor; para mais de um, o Spring Session com o Postgres
                .sessionManagement(sessao -> sessao
                        .maximumSessions(-1)
                        .sessionRegistry(sessoes)
                        .expiredSessionStrategy(derrubada -> {
                            HttpServletRequest pedido = derrubada.getRequest();
                            HttpServletResponse resposta = derrubada.getResponse();
                            // O Spring apaga o token de CSRF junto com a sessão: sem um novo, entrar de novo daria 403
                            CookieCsrfTokenRepository tokens = CookieCsrfTokenRepository.withHttpOnlyFalse(); // o mesmo do spa()
                            tokens.saveToken(tokens.generateToken(pedido), pedido, resposta);
                            tratador.resolveException(pedido, resposta, null, new InsufficientAuthenticationException("Sessão encerrada."));
                        }))
                .formLogin(formulario -> formulario
                        .loginProcessingUrl("/api/login")
                        .usernameParameter("email")
                        .passwordParameter("senha")
                        .successHandler((pedido, resposta, conta) -> {
                            tentativas.acertou(conta.getName());
                            carregarToken(pedido); // o login trocou o token: o novo já vai nesta resposta, e o próximo POST não leva 403
                            resposta.setStatus(HttpStatus.NO_CONTENT.value());
                        })
                        .failureHandler((pedido, resposta, erro) -> tratador.resolveException(pedido, resposta, null, erro)))
                .logout(sair -> sair
                        .logoutUrl("/api/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                // Para a interface em React (fase 6): o token vai num cookie que o JavaScript lê (XSRF-TOKEN) e volta no
                // cabeçalho X-XSRF-TOKEN. Outro site até consegue fazer o navegador mandar o cookie, mas não consegue lê-lo.
                .csrf(csrf -> csrf.spa())
                // A interface só carrega o que é do próprio Patrimo: script, estilo, fonte e imagem (a etiqueta em SVG).
                // Um script injetado de outro lugar não roda, e nenhum site consegue pôr o Patrimo dentro de um iframe.
                .headers(cabecalhos -> cabecalhos.contentSecurityPolicy(csp -> csp.policyDirectives(
                        "default-src 'self'; img-src 'self' data:; object-src 'none'; base-uri 'self'; "
                                + "form-action 'self'; frame-ancestors 'none'")))
                // O spa() só grava o cookie quando alguém lê o token, e uma API JSON nunca lê. Este filtro lê em toda
                // requisição: quem chega sem o cookie (a primeira visita, ou logo depois do login, que troca o token) recebe um.
                .addFilterAfter((pedido, resposta, cadeia) -> {
                    carregarToken(pedido);
                    cadeia.doFilter(pedido, resposta);
                }, CsrfFilter.class)
                // Sem "voltar para onde estava depois do login": numa API isso só abria uma sessão para cada anônimo que levasse 401
                .requestCache(cache -> cache.disable())
                .exceptionHandling(erros -> erros
                        .authenticationEntryPoint((pedido, resposta, erro) -> tratador.resolveException(pedido, resposta, null, erro))
                        .accessDeniedHandler((pedido, resposta, erro) -> tratador.resolveException(pedido, resposta, null, erro)));
        return http.build();
    }

    @Bean
    SessionRegistry sessoesAbertas() {
        return new SessionRegistryImpl();
    }

    // Avisa o registro quando uma sessão acaba sozinha: sem isto, a lista dele só cresceria
    @Bean
    HttpSessionEventPublisher avisosDeSessao() {
        return new HttpSessionEventPublisher();
    }

    // Ler o token é o que faz o cookie XSRF-TOKEN ser gravado na resposta
    private static void carregarToken(ServletRequest pedido) {
        if (pedido.getAttribute(CsrfToken.class.getName()) instanceof CsrfToken token) {
            token.getToken();
        }
    }

    // O login e o logout são filtros, não controllers, e o Swagger não os vê sozinho. Documentados aqui como formulário,
    // dá para entrar pelo próprio Swagger, que manda o token de CSRF do cookie (springdoc.swagger-ui.csrf.enabled).
    @Bean
    OpenApiCustomizer loginNoSwagger() {
        Schema<?> formulario = new ObjectSchema()
                .addProperty("email", new StringSchema().format("email"))
                .addProperty("senha", new StringSchema().format("password"))
                .required(List.of("email", "senha"));
        Operation entrar = new Operation().addTagsItem("login")
                .summary("Entrar: 204 com o cookie da sessão, ou 401 se o e-mail ou a senha não conferem")
                .requestBody(new RequestBody().required(true).content(
                        new Content().addMediaType("application/x-www-form-urlencoded", new MediaType().schema(formulario))))
                .responses(new ApiResponses()
                        .addApiResponse("204", new ApiResponse().description("Entrou"))
                        .addApiResponse("401", new ApiResponse().description("E-mail ou senha incorretos"))
                        .addApiResponse("429", new ApiResponse().description("Senhas erradas demais: espere o Retry-After")));
        Operation sair = new Operation().addTagsItem("login").summary("Sair")
                .responses(new ApiResponses().addApiResponse("204", new ApiResponse().description("Saiu")));
        return api -> api.path("/api/login", new PathItem().post(entrar)).path("/api/logout", new PathItem().post(sair));
    }

    // {bcrypt}$2a$10$...: o prefixo diz o algoritmo, então dá para trocar de algoritmo sem invalidar as senhas que já existem
    @Bean
    PasswordEncoder codificador() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
