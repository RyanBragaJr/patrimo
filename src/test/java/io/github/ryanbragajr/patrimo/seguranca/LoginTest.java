package io.github.ryanbragajr.patrimo.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;

import com.jayway.jsonpath.JsonPath;
import io.github.ryanbragajr.patrimo.TestcontainersConfiguration;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import io.github.ryanbragajr.patrimo.pessoa.Pessoa;
import io.github.ryanbragajr.patrimo.pessoa.PessoaRepository;
import io.github.ryanbragajr.patrimo.usuario.AtualizacaoDeUsuarioRequest;
import io.github.ryanbragajr.patrimo.usuario.Papel;
import io.github.ryanbragajr.patrimo.usuario.SenhasVazadas;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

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

    // A única peça trocada: ela consulta a internet, e um teste não pode depender disso (SenhasVazadasTest cuida dela)
    @MockitoBean
    SenhasVazadas vazadas;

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

    /** As 6 respostas de quem erra 5 vezes e, na sexta, manda a senha certa. */
    private List<HttpResponse<String>> errarCincoEAcertar(String email, String senhaCerta) throws Exception {
        Navegador navegador = new Navegador();
        navegador.get("/api/eu");
        List<HttpResponse<String>> respostas = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            respostas.add(navegador.entrar(email, "senha errada número " + i, true));
        }
        respostas.add(navegador.entrar(email, senhaCerta, true));
        return respostas;
    }

    @Test
    void depoisDeCincoErrosNemASenhaCertaEntra() throws Exception {
        String senha = novoLogin(novaPessoa("Fabi Forca", "fabi.forca@empresa.com"), Papel.COLABORADOR);

        List<HttpResponse<String>> daFabi = errarCincoEAcertar("fabi.forca@empresa.com", senha);
        List<HttpResponse<String>> deNinguem = errarCincoEAcertar("nao.existe@empresa.com", senha);

        assertThat(daFabi).extracting(HttpResponse::statusCode).containsExactly(401, 401, 401, 401, 401, 429);
        HttpResponse<String> barrada = daFabi.getLast();
        assertThat(JsonPath.<String>read(barrada.body(), "$.detail"))
                .isEqualTo("Muitas tentativas. Espere 1 minuto e tente de novo.");
        assertThat(Integer.parseInt(barrada.headers().firstValue("Retry-After").orElseThrow())).isBetween(1, 60);
        // Quem não tem login recebe exatamente o mesmo: o limite não revela quem tem
        assertThat(deNinguem).extracting(HttpResponse::statusCode).containsExactly(401, 401, 401, 401, 401, 429);
        assertThat(JsonPath.<String>read(deNinguem.getLast().body(), "$.detail"))
                .isEqualTo(JsonPath.<String>read(barrada.body(), "$.detail"));
    }

    @Test
    void vinteSenhasNoMesmoInstanteNaoPassamJuntas() throws Exception {
        novoLogin(novaPessoa("Rita Rajada", "rita.rajada@empresa.com"), Papel.COLABORADOR);
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<Integer>> pedidos = new ArrayList<>();
        try (ExecutorService linhas = Executors.newFixedThreadPool(20)) {
            for (int i = 0; i < 20; i++) {
                Navegador navegador = new Navegador();
                navegador.get("/api/eu");
                String chute = "chute número " + i;
                pedidos.add(linhas.submit(() -> {
                    largada.await();
                    return navegador.entrar("rita.rajada@empresa.com", chute, true).statusCode();
                }));
            }
            largada.countDown();
        }

        List<Integer> codigos = new ArrayList<>();
        for (Future<Integer> pedido : pedidos) {
            codigos.add(pedido.get());
        }
        assertThat(codigos).filteredOn(codigo -> codigo == 401).hasSize(5);
        assertThat(codigos).filteredOn(codigo -> codigo == 429).hasSize(15);
    }

    @Test
    void aSenhaAtualTemOMesmoLimite() throws Exception {
        String senha = novoLogin(novaPessoa("Caco Chute", "caco.chute@empresa.com"), Papel.COLABORADOR);
        Navegador navegador = logado("caco.chute@empresa.com", senha);
        String troca = "{\"senhaAtual\": \"%s\", \"novaSenha\": \"pão de queijo com café\"}";

        for (int i = 0; i < 5; i++) {
            assertThat(navegador.json("PUT", "/api/eu/senha", troca.formatted("chute " + i)).statusCode()).isEqualTo(422);
        }
        assertThat(navegador.json("PUT", "/api/eu/senha", troca.formatted(senha)).statusCode()).isEqualTo(429);
    }

    @Test
    void aSenhaVazadaNaoEntra() throws Exception {
        String senha = novoLogin(novaPessoa("Vera Vazada", "vera.vazada@empresa.com"), Papel.COLABORADOR);
        Navegador navegador = logado("vera.vazada@empresa.com", senha);
        doThrow(new RegraVioladaException("Esta senha já vazou.")).when(vazadas).recusarVazada("uma senha já vazada");

        HttpResponse<String> recusada = navegador.json("PUT", "/api/eu/senha",
                "{\"senhaAtual\": \"%s\", \"novaSenha\": \"uma senha já vazada\"}".formatted(senha));

        assertThat(recusada.statusCode()).isEqualTo(422);
        assertThat(recusada.body()).contains("Esta senha já vazou.");
        logado("vera.vazada@empresa.com", senha); // a de antes continua valendo
    }

    @Test
    void desativarOuMudarOPapelDerrubaASessaoNaHora() throws Exception {
        Navegador gestor = logado("gina.guarda@empresa.com",
                novoLogin(novaPessoa("Gina Guarda", "gina.guarda@empresa.com"), Papel.GESTOR));
        Pessoa davi = novaPessoa("Davi Dentro", "davi.dentro@empresa.com");
        String senha = novoLogin(davi, Papel.COLABORADOR);
        Navegador noPc = logado("davi.dentro@empresa.com", senha);
        Navegador noCelular = logado("davi.dentro@empresa.com", senha);
        assertThat(noPc.get("/api/hoje").statusCode()).isEqualTo(403);

        assertThat(gestor.json("PUT", "/api/usuarios/" + davi.getId(), "{\"papel\": \"GESTOR\", \"ativo\": true}")
                .statusCode()).isEqualTo(200);

        HttpResponse<String> depois = noPc.get("/api/eu");
        assertThat(depois.statusCode()).isEqualTo(401);
        assertThat(depois.body()).contains("Entre no Patrimo para continuar.");
        assertThat(noCelular.get("/api/eu").statusCode()).isEqualTo(401);
        // No mesmo navegador, entrando de novo, o papel novo já vale
        assertThat(noPc.entrar("davi.dentro@empresa.com", senha, true).statusCode()).isEqualTo(204);
        assertThat(noPc.get("/api/hoje").statusCode()).isEqualTo(200);

        assertThat(gestor.json("PUT", "/api/usuarios/" + davi.getId(), "{\"papel\": \"GESTOR\", \"ativo\": false}")
                .statusCode()).isEqualTo(200);
        assertThat(noPc.get("/api/hoje").statusCode()).isEqualTo(401);
        assertThat(gestor.get("/api/eu").statusCode()).isEqualTo(200); // a sessão dos outros não muda
    }

    @Test
    void aSenhaNovaDoGestorDerrubaAPessoaMasNaoQuemAGerou() throws Exception {
        Pessoa gael = novaPessoa("Gael Gerador", "gael.gerador@empresa.com");
        Pessoa nara = novaPessoa("Nara Nova", "nara.nova@empresa.com");
        Navegador gestor = logado("gael.gerador@empresa.com", novoLogin(gael, Papel.GESTOR));
        Navegador daNara = logado("nara.nova@empresa.com", novoLogin(nara, Papel.COLABORADOR));

        assertThat(gestor.json("POST", "/api/usuarios/" + nara.getId() + "/senha", "{}").statusCode()).isEqualTo(200);
        assertThat(daNara.get("/api/eu").statusCode()).isEqualTo(401);

        // Para si mesmo: a senha só aparece uma vez, e ele ainda precisa estar dentro para copiá-la
        assertThat(gestor.json("POST", "/api/usuarios/" + gael.getId() + "/senha", "{}").statusCode()).isEqualTo(200);
        assertThat(gestor.get("/api/eu").statusCode()).isEqualTo(200);
    }

    @Test
    void trocarAPropriaSenhaDerrubaSoAsOutrasSessoes() throws Exception {
        String senha = novoLogin(novaPessoa("Olga Outras", "olga.outras@empresa.com"), Papel.COLABORADOR);
        Navegador esquecida = logado("olga.outras@empresa.com", senha);
        Navegador atual = logado("olga.outras@empresa.com", senha);

        assertThat(atual.json("PUT", "/api/eu/senha",
                "{\"senhaAtual\": \"%s\", \"novaSenha\": \"pão de queijo com café\"}".formatted(senha)).statusCode()).isEqualTo(204);

        assertThat(esquecida.get("/api/eu").statusCode()).isEqualTo(401);
        assertThat(atual.get("/api/eu").statusCode()).isEqualTo(200);
    }

    @Test
    void quemHerdaOEmailDeOutraPessoaNaoHerdaASessaoDela() throws Exception {
        Navegador gestor = logado("zeca.zelo@empresa.com",
                novoLogin(novaPessoa("Zeca Zelo", "zeca.zelo@empresa.com"), Papel.GESTOR));
        Pessoa antiga = novaPessoa("Iris Antiga", "recepcao@empresa.com");
        Pessoa nova = novaPessoa("Ivo Novo", "ivo.novo@empresa.com");
        Navegador daAntiga = logado("recepcao@empresa.com", novoLogin(antiga, Papel.COLABORADOR));
        String senhaDoNovo = novoLogin(nova, Papel.COLABORADOR);
        // O e-mail da recepção troca de mãos com a Iris ainda logada
        gestor.json("PUT", "/api/pessoas/" + antiga.getId(), "{\"nome\": \"Iris Antiga\", \"email\": \"iris@empresa.com\"}");
        gestor.json("PUT", "/api/pessoas/" + nova.getId(), "{\"nome\": \"Ivo Novo\", \"email\": \"recepcao@empresa.com\"}");
        Navegador doNovo = logado("recepcao@empresa.com", senhaDoNovo);

        gestor.json("PUT", "/api/usuarios/" + nova.getId(), "{\"papel\": \"COLABORADOR\", \"ativo\": false}");

        assertThat(doNovo.get("/api/eu").statusCode()).isEqualTo(401);
        assertThat(daAntiga.get("/api/eu").statusCode()).isEqualTo(200);
    }

    @Test
    void oPrimeiroGestorNasceuNaSubida() { // escolha 3 do Ryan
        String papel = jdbc.queryForObject("select u.papel from usuario u join pessoa p on p.id = u.pessoa_id"
                + " where p.email = 'admin@patrimo.local'", String.class);
        assertThat(papel).isEqualTo("GESTOR");
    }
}
