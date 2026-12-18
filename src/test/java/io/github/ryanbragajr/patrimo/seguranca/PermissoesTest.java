package io.github.ryanbragajr.patrimo.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ryanbragajr.patrimo.TestcontainersConfiguration;
import io.github.ryanbragajr.patrimo.usuario.Conta;
import io.github.ryanbragajr.patrimo.usuario.Papel;
import io.github.ryanbragajr.patrimo.web.Paginas;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * A matriz de permissões (seguranca/Permissoes, a escolha 1 do Ryan) conferida rota por rota, contra o app de verdade.
 * Sem o atalho do ComoGestor: cada teste diz quem está pedindo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PermissoesTest {

    record Rota(HttpMethod metodo, String caminho, boolean colaboradorPode) {
        @Override
        public String toString() {
            return metodo + " " + caminho;
        }
    }

    // Toda rota da API e o que o colaborador pode. O gestor pode todas; o anônimo, nenhuma.
    private static final String MATRIZ = """
            GET    /api/ativos                       | pode
            GET    /api/ativos/{id}                  | pode
            GET    /api/ativos/codigo/{codigo}       | pode
            GET    /api/ativos/disponiveis           | pode
            GET    /api/ativos/{id}/agenda           | pode
            GET    /api/categorias                   | pode
            GET    /api/eu                           | pode
            PUT    /api/eu/senha                     | pode
            GET    /api/eu/reservas                  | pode
            GET    /api/eu/emprestimos               | pode
            POST   /api/reservas                     | pode
            POST   /api/reservas/{id}/cancelamento   | pode
            POST   /api/ativos                       | 403
            PUT    /api/ativos/{id}                  | 403
            DELETE /api/ativos/{id}                  | 403
            GET    /api/ativos/{id}/historico        | 403
            GET    /api/ativos/{id}/depreciacao      | 403
            GET    /api/ativos/{id}/etiqueta.svg     | 403
            POST   /api/ativos/{id}/baixa            | 403
            PUT    /api/categorias/{id}/depreciacao  | 403
            GET    /api/relatorios/patrimonio.csv    | 403
            GET    /api/hoje                         | 403
            GET    /api/emprestimos                  | 403
            GET    /api/emprestimos/atrasados        | 403
            GET    /api/emprestimos/{id}             | 403
            POST   /api/emprestimos                  | 403
            POST   /api/emprestimos/{id}/devolucao   | 403
            GET    /api/manutencoes                  | 403
            GET    /api/manutencoes/{id}             | 403
            POST   /api/manutencoes                  | 403
            POST   /api/manutencoes/{id}/fechamento  | 403
            GET    /api/pessoas                      | 403
            GET    /api/pessoas/{id}                 | 403
            POST   /api/pessoas                      | 403
            PUT    /api/pessoas/{id}                 | 403
            GET    /api/reservas                     | 403
            GET    /api/reservas/{id}                | 403
            POST   /api/reservas/{id}/retirada       | 403
            POST   /api/reservas/{id}/devolucao      | 403
            GET    /api/usuarios                     | 403
            POST   /api/usuarios                     | 403
            PUT    /api/usuarios/{pessoaId}          | 403
            POST   /api/usuarios/{pessoaId}/senha    | 403
            """;

    private static final Conta COLABORADOR = new Conta(999_999L, "colaborador@teste.local", "x", Papel.COLABORADOR);
    private static final Conta GESTOR = new Conta(999_998L, "gestor@teste.local", "x", Papel.GESTOR);

    @Autowired
    MockMvc mvc;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    RequestMappingHandlerMapping rotasDoApp;

    static List<Rota> matriz() {
        return MATRIZ.lines().map(linha -> {
            String[] partes = linha.split("\\s*\\|\\s*|\\s+");
            return new Rota(HttpMethod.valueOf(partes[0]), partes[1], partes[2].equals("pode"));
        }).toList();
    }

    // Um id que não existe: quem passa pela segurança recebe 404 ou 400 do serviço, nunca 401 ou 403
    private static MockHttpServletRequestBuilder pedido(Rota rota) {
        return request(rota.metodo(), rota.caminho().replaceAll("\\{\\w+}", "999999"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")
                .with(csrf());
    }

    private int codigo(MockHttpServletRequestBuilder pedido) throws Exception {
        return mvc.perform(pedido).andReturn().getResponse().getStatus();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("matriz")
    void semLoginNadaDaApiAbre(Rota rota) throws Exception {
        mvc.perform(pedido(rota))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Entre no Patrimo para continuar."));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("matriz")
    void oColaboradorPodeSoOQueAMatrizDiz(Rota rota) throws Exception {
        int recebido = codigo(pedido(rota).with(user(COLABORADOR)));

        if (rota.colaboradorPode()) {
            assertThat(recebido).isNotIn(401, 403).isLessThan(500);
        } else {
            assertThat(recebido).isEqualTo(403);
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("matriz")
    void oGestorPodeTudo(Rota rota) throws Exception {
        assertThat(codigo(pedido(rota).with(user(GESTOR)))).isNotIn(401, 403).isLessThan(500);
    }

    // Uma rota nova que ninguém pôs na matriz faz este teste falhar: alguém tem de decidir quem pode usá-la
    @Test
    void todaRotaDaApiEstaNaMatriz() {
        List<String> doApp = rotasDoApp.getHandlerMethods().keySet().stream()
                .flatMap(info -> info.getPathPatternsCondition().getPatternValues().stream()
                        .filter(caminho -> caminho.startsWith("/api/"))
                        .flatMap(caminho -> info.getMethodsCondition().getMethods().stream()
                                .map(metodo -> metodo + " " + caminho)))
                .toList();

        assertThat(doApp).doesNotHaveDuplicates()
                .containsExactlyInAnyOrderElementsOf(matriz().stream().map(Rota::toString).toList());
    }

    @Test
    void aDocumentacaoEASaudeSaoAbertas() throws Exception {
        // O login é um filtro, não um controller: o Swagger só o mostra porque a Seguranca o documenta, como formulário
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/login'].post.requestBody.content['application/x-www-form-urlencoded']"
                        + ".schema.required").value(org.hamcrest.Matchers.contains("email", "senha")));
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        assertThat(codigo(get("/swagger-ui.html"))).isLessThan(400);
    }

    // A interface: toda rota dela entrega o index.html sem login (o HTML não tem dado), com a CSP no cabeçalho
    @ParameterizedTest(name = "{0}")
    @MethodSource("paginas")
    void asPaginasDaInterfaceSaoAbertas(String rota) throws Exception {
        mvc.perform(get(rota.replaceAll("\\{\\w+}", "PAT-000001")))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"))
                .andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")));
    }

    static List<String> paginas() {
        return List.of(Paginas.ROTAS);
    }

    @Test
    void oIndexEOsArquivosDoBuildSaoAbertos() throws Exception {
        mvc.perform(get("/index.html")).andExpect(status().isOk()).andExpect(content().string(containsString("raiz")));
        // Um arquivo que não existe dá 404, não 401: a pasta é aberta, mas não inventa nada
        mvc.perform(get("/assets/nao-existe.js")).andExpect(status().isNotFound());
    }

    @Test
    void foraDaMatrizNemOGestorEntra() throws Exception { // a última linha da matriz: denyAll
        mvc.perform(get("/actuator/env").with(user(GESTOR))).andExpect(status().isForbidden());
        mvc.perform(get("/qualquer-coisa").with(user(GESTOR))).andExpect(status().isForbidden());
    }

    @Test
    void semOTokenDeCsrfNadaQueEscreveAbre() throws Exception {
        mvc.perform(request(HttpMethod.POST, "/api/pessoas").with(user(GESTOR))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nome\": \"Sem Token\", \"email\": \"t@t.com\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(
                        "Falta o token de CSRF: mande o cookie XSRF-TOKEN de volta no cabeçalho X-XSRF-TOKEN."));
    }
}
