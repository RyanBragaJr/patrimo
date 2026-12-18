package io.github.ryanbragajr.patrimo.seguranca;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import io.github.ryanbragajr.patrimo.TestcontainersConfiguration;
import io.github.ryanbragajr.patrimo.pessoa.Pessoa;
import io.github.ryanbragajr.patrimo.pessoa.PessoaRepository;
import io.github.ryanbragajr.patrimo.usuario.AtualizacaoDeUsuarioRequest;
import io.github.ryanbragajr.patrimo.usuario.Papel;
import io.github.ryanbragajr.patrimo.usuario.UsuarioRequest;
import io.github.ryanbragajr.patrimo.usuario.UsuarioService;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * O login como a interface vai usar: HTTP de verdade, com cookies, sem nenhum atalho de teste.
 * O Navegador abaixo guarda os cookies e devolve o token de CSRF no cabeçalho, como o React fará na fase 6.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class LoginTest {

    private static final OffsetDateTime AMANHA =
            OffsetDateTime.now(ZoneId.of("America/Sao_Paulo")).plusDays(1).truncatedTo(ChronoUnit.DAYS);

    @Value("${local.server.port}")
    int porta;

    @Autowired
    UsuarioService usuarios;

    @Autowired
    PessoaRepository pessoas;

    @Autowired
    JdbcTemplate jdbc;

    /** Um navegador de mentira: 127.0.0.1 porque o CookieManager do Java não guarda cookie de "localhost", sem ponto. */
    final class Navegador {

        private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        private final HttpClient http = HttpClient.newBuilder().cookieHandler(cookies).build();

        HttpResponse<String> get(String caminho) throws Exception {
            return http.send(HttpRequest.newBuilder(uri(caminho)).GET().build(), BodyHandlers.ofString());
        }

        HttpResponse<String> entrar(String email, String senha, boolean comToken) throws Exception {
            String formulario = "email=" + URLEncoder.encode(email, StandardCharsets.UTF_8)
                    + "&senha=" + URLEncoder.encode(senha, StandardCharsets.UTF_8);
            HttpRequest.Builder pedido = HttpRequest.newBuilder(uri("/api/login"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(BodyPublishers.ofString(formulario));
            return http.send((comToken ? comToken(pedido) : pedido).build(), BodyHandlers.ofString());
        }

        HttpResponse<String> json(String metodo, String caminho, String corpo) throws Exception {
            HttpRequest.Builder pedido = HttpRequest.newBuilder(uri(caminho))
                    .header("Content-Type", "application/json")
                    .method(metodo, BodyPublishers.ofString(corpo));
            return http.send(comToken(pedido).build(), BodyHandlers.ofString());
        }

        HttpResponse<String> sair() throws Exception {
            return http.send(comToken(HttpRequest.newBuilder(uri("/api/logout")).POST(BodyPublishers.noBody())).build(),
                    BodyHandlers.ofString());
        }

        Optional<String> cookie(String nome) {
            return cookies.getCookieStore().getCookies().stream()
                    .filter(cookie -> cookie.getName().equals(nome))
                    .map(HttpCookie::getValue)
                    .findFirst();
        }

        // O que a interface faz: lê o cookie XSRF-TOKEN e devolve o valor no cabeçalho
        private HttpRequest.Builder comToken(HttpRequest.Builder pedido) {
            cookie("XSRF-TOKEN").ifPresent(token -> pedido.header("X-XSRF-TOKEN", token));
            return pedido;
        }

        private URI uri(String caminho) {
            return URI.create("http://127.0.0.1:" + porta + caminho);
        }
    }

    private static String setCookie(HttpResponse<String> resposta, String nome) {
        return resposta.headers().allValues("Set-Cookie").stream()
                .filter(cabecalho -> cabecalho.startsWith(nome + "="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("A resposta não mandou o cookie " + nome));
    }

    private static long id(HttpResponse<String> resposta) {
        return ((Number) JsonPath.read(resposta.body(), "$.id")).longValue();
    }

    private Pessoa novaPessoa(String nome, String email) {
        Pessoa pessoa = new Pessoa();
        pessoa.setNome(nome);
        pessoa.setEmail(email);
        return pessoas.save(pessoa);
    }

    /** Dá login a uma pessoa nova e devolve a senha temporária, como o gestor recebe em POST /api/usuarios. */
    private String novoLogin(Pessoa pessoa, Papel papel) {
        return usuarios.criar(new UsuarioRequest(pessoa.getId(), papel)).senhaTemporaria();
    }

    /** Abre o navegador, pega o token de CSRF e entra. */
    private Navegador logado(String email, String senha) throws Exception {
        Navegador navegador = new Navegador();
        navegador.get("/api/eu");
        assertThat(navegador.entrar(email, senha, true).statusCode()).isEqualTo(204);
        return navegador; // sem outro GET: a resposta do login já trouxe o token novo
    }

    @Test
    void oLoginDaInterfaceDoComecoAoFim() throws Exception {
        String senha = novoLogin(novaPessoa("Lia Login", "lia.login@empresa.com"), Papel.COLABORADOR);
        Navegador navegador = new Navegador();

        // Sem login: 401, sem sessão aberta à toa, e o cookie do token já chega, legível pelo JavaScript
        HttpResponse<String> anonimo = navegador.get("/api/eu");
        assertThat(anonimo.statusCode()).isEqualTo(401);
        assertThat(anonimo.body()).contains("Entre no Patrimo para continuar.");
        assertThat(setCookie(anonimo, "XSRF-TOKEN")).doesNotContainIgnoringCase("HttpOnly");
        assertThat(navegador.cookie("JSESSIONID")).isEmpty();
        String tokenAntes = navegador.cookie("XSRF-TOKEN").orElseThrow();

        // Até o login exige o token: outro site não consegue logar alguém na conta dele (login CSRF)
        assertThat(navegador.entrar("lia.login@empresa.com", senha, false).statusCode()).isEqualTo(403);

        HttpResponse<String> errada = navegador.entrar("lia.login@empresa.com", "uma senha que não é a dela", true);
        assertThat(errada.statusCode()).isEqualTo(401);
        assertThat(errada.body()).contains("E-mail ou senha incorretos.");

        // O e-mail não diferencia maiúsculas, como no cadastro da pessoa
        HttpResponse<String> certa = navegador.entrar("Lia.Login@Empresa.com", senha, true);
        assertThat(certa.statusCode()).isEqualTo(204);
        assertThat(setCookie(certa, "JSESSIONID")).containsIgnoringCase("HttpOnly").containsIgnoringCase("SameSite=Lax");
        // O login troca o token de CSRF (o de antes podia ter vazado), e o novo já vem na própria resposta
        assertThat(navegador.cookie("XSRF-TOKEN")).get().isNotEqualTo(tokenAntes);

        HttpResponse<String> eu = navegador.get("/api/eu");
        assertThat(eu.statusCode()).isEqualTo(200);
        assertThat(eu.body()).contains("\"email\":\"lia.login@empresa.com\"", "\"papel\":\"COLABORADOR\"");

        assertThat(navegador.sair().statusCode()).isEqualTo(204);
        assertThat(navegador.get("/api/eu").statusCode()).isEqualTo(401);
    }

    @Test
    void contaInativaEEmailDesconhecidoRecebemOMesmoErro() throws Exception {
        Pessoa rui = novaPessoa("Rui Inativo", "rui.inativo@empresa.com");
        String senha = novoLogin(rui, Papel.COLABORADOR);
        usuarios.atualizar(rui.getId(), new AtualizacaoDeUsuarioRequest(Papel.COLABORADOR, false));
        Navegador navegador = new Navegador();
        navegador.get("/api/eu");

        HttpResponse<String> inativo = navegador.entrar("rui.inativo@empresa.com", senha, true);
        HttpResponse<String> desconhecido = navegador.entrar("ninguem@empresa.com", senha, true);

        assertThat(inativo.statusCode()).isEqualTo(401);
        assertThat(desconhecido.statusCode()).isEqualTo(401);
        assertThat(JsonPath.<String>read(inativo.body(), "$.detail"))
                .isEqualTo(JsonPath.<String>read(desconhecido.body(), "$.detail"));
    }

    @Test
    void senhaGiganteNoLoginDa401ENao500() throws Exception { // o bcrypt só lê 72 bytes
        novoLogin(novaPessoa("Gui Gigante", "gui.gigante@empresa.com"), Papel.COLABORADOR);
        Navegador navegador = new Navegador();
        navegador.get("/api/eu");

        assertThat(navegador.entrar("gui.gigante@empresa.com", "a".repeat(100), true).statusCode()).isEqualTo(401);
        assertThat(navegador.entrar("ninguem@empresa.com", "a".repeat(100), true).statusCode()).isEqualTo(401);
    }

    @Test
    void trocarASenha() throws Exception { // escolha 4 do Ryan: 15 caracteres
        String temporaria = novoLogin(novaPessoa("Teo Troca", "teo.troca@empresa.com"), Papel.COLABORADOR);
        Navegador navegador = logado("teo.troca@empresa.com", temporaria);

        HttpResponse<String> curta = navegador.json("PUT", "/api/eu/senha",
                "{\"senhaAtual\": \"%s\", \"novaSenha\": \"14 caracteres!\"}".formatted(temporaria));
        assertThat(curta.statusCode()).isEqualTo(400);
        assertThat(JsonPath.<String>read(curta.body(), "$.campos.novaSenha")).isEqualTo("deve ter pelo menos 15 caracteres");

        HttpResponse<String> trocada = navegador.json("PUT", "/api/eu/senha",
                "{\"senhaAtual\": \"%s\", \"novaSenha\": \"pão de queijo com café\"}".formatted(temporaria));
        assertThat(trocada.statusCode()).isEqualTo(204);
        String hash = jdbc.queryForObject("select u.senha_hash from usuario u join pessoa p on p.id = u.pessoa_id"
                + " where p.email = 'teo.troca@empresa.com'", String.class);
        assertThat(hash).startsWith("{bcrypt}").doesNotContain("queijo");

        navegador.sair();
        navegador.get("/api/eu");
        assertThat(navegador.entrar("teo.troca@empresa.com", temporaria, true).statusCode()).isEqualTo(401);
        assertThat(navegador.entrar("teo.troca@empresa.com", "pão de queijo com café", true).statusCode()).isEqualTo(204);
    }

    @Test
    void oColaboradorSoMexeNoQueEhSeu() throws Exception { // escolha 2 do Ryan: 403
        Pessoa gaia = novaPessoa("Gaia Gestora", "gaia.gestora@empresa.com");
        Pessoa ana = novaPessoa("Ana Dona", "ana.dona@empresa.com");
        Pessoa bruno = novaPessoa("Bruno Outro", "bruno.outro@empresa.com");
        Navegador gestor = logado("gaia.gestora@empresa.com", novoLogin(gaia, Papel.GESTOR));
        Navegador daAna = logado("ana.dona@empresa.com", novoLogin(ana, Papel.COLABORADOR));

        long carro = id(gestor.json("POST", "/api/ativos", """
                {"nome": "Carro da frota", "categoriaId": 1, "dataAquisicao": "2025-03-10", "valorAquisicao": 4500.00,
                 "reservavel": true}
                """));
        String reserva = "{\"ativoId\": %d, \"pessoaId\": %d, \"inicio\": \"%s\", \"fim\": \"%s\"}";
        long doBruno = id(gestor.json("POST", "/api/reservas",
                reserva.formatted(carro, bruno.getId(), AMANHA.withHour(9), AMANHA.withHour(12))));

        HttpResponse<String> paraOBruno = daAna.json("POST", "/api/reservas",
                reserva.formatted(carro, bruno.getId(), AMANHA.withHour(14), AMANHA.withHour(16)));
        assertThat(paraOBruno.statusCode()).isEqualTo(403);
        assertThat(paraOBruno.body()).contains("Você só pode reservar para você.");

        HttpResponse<String> paraSi = daAna.json("POST", "/api/reservas",
                reserva.formatted(carro, ana.getId(), AMANHA.withHour(14), AMANHA.withHour(16)));
        assertThat(paraSi.statusCode()).isEqualTo(201);

        HttpResponse<String> cancelarDoBruno = daAna.json("POST", "/api/reservas/" + doBruno + "/cancelamento", "{}");
        assertThat(cancelarDoBruno.statusCode()).isEqualTo(403);
        assertThat(cancelarDoBruno.body()).contains("Só quem fez a reserva ou um gestor pode cancelar.");

        HttpResponse<String> minhas = daAna.get("/api/eu/reservas");
        assertThat(JsonPath.<Integer>read(minhas.body(), "$.page.totalElements")).isEqualTo(1);
        assertThat(JsonPath.<String>read(minhas.body(), "$.content[0].pessoa.email")).isEqualTo("ana.dona@empresa.com");

        assertThat(daAna.json("POST", "/api/reservas/" + id(paraSi) + "/cancelamento", "{}").statusCode()).isEqualTo(200);
        assertThat(gestor.json("POST", "/api/reservas/" + doBruno + "/cancelamento", "{}").statusCode()).isEqualTo(200);
    }

    @Test
    void aSenhaNuncaSaiNasRespostas() throws Exception {
        Pessoa sara = novaPessoa("Sara Sigilo", "sara.sigilo@empresa.com");
        Pessoa nina = novaPessoa("Nina Nova", "nina.nova@empresa.com");
        Navegador gestor = logado("sara.sigilo@empresa.com", novoLogin(sara, Papel.GESTOR));

        HttpResponse<String> criado = gestor.json("POST", "/api/usuarios",
                "{\"pessoaId\": %d, \"papel\": \"COLABORADOR\"}".formatted(nina.getId()));
        HttpResponse<String> lista = gestor.get("/api/usuarios?size=100");

        assertThat(criado.statusCode()).isEqualTo(201);
        assertThat(criado.body()).contains("senhaTemporaria").doesNotContain("{bcrypt}", "senhaHash");
        assertThat(lista.body()).contains("nina.nova@empresa.com").doesNotContain("{bcrypt}", "senha");
        // A senha temporária entra de verdade
        logado("nina.nova@empresa.com", JsonPath.read(criado.body(), "$.senhaTemporaria"));
    }

    @Test
    void oPrimeiroGestorNasceuNaSubida() { // escolha 3 do Ryan
        String papel = jdbc.queryForObject("select u.papel from usuario u join pessoa p on p.id = u.pessoa_id"
                + " where p.email = 'admin@patrimo.local'", String.class);
        assertThat(papel).isEqualTo("GESTOR");
    }
}
