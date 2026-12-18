package io.github.ryanbragajr.patrimo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * A fase 2 de ponta a ponta, com o Postgres de verdade: empréstimos, consertos, baixa e a linha do tempo.
 * Os testes dividem o mesmo banco com os da fase 1, então cada um usa itens e e-mails só seus.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, ComoGestor.class})
class CicloDoAtivoIntegracaoTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    private ResultActions postar(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long criar(String url, String json) throws Exception {
        String resposta = postar(url, json).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private long novoNotebook(String nome) throws Exception {
        return criar("/api/ativos", """
                {"nome": "%s", "categoriaId": 1, "dataAquisicao": "2025-03-10", "valorAquisicao": 4500.00}
                """.formatted(nome));
    }

    private long novaPessoa(String nome, String email) throws Exception {
        return criar("/api/pessoas", """
                {"nome": "%s", "email": "%s"}
                """.formatted(nome, email));
    }

    private static String emprestimo(long ativoId, long pessoaId) {
        return """
                {"ativoId": %d, "pessoaId": %d}
                """.formatted(ativoId, pessoaId);
    }

    @Test
    void cicloCompletoDeUmNotebook() throws Exception {
        long notebook = novoNotebook("Notebook do ciclo");
        long ana = novaPessoa("Ana Ciclo", "ana.ciclo@empresa.com");

        // Empresta; um segundo empréstimo do mesmo item é recusado
        long primeiro = criar("/api/emprestimos", emprestimo(notebook, ana));
        postar("/api/emprestimos", emprestimo(notebook, ana))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", matchesPattern("Não dá para emprestar: o PAT-\\d{6} está em uso\\.")));

        // Devolve e volta a ficar disponível
        mvc.perform(post("/api/emprestimos/{id}/devolucao", primeiro))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.devolvidoEm").isNotEmpty());
        mvc.perform(get("/api/ativos/{id}", notebook)).andExpect(jsonPath("$.status").value("DISPONIVEL"));

        // Vai para o conserto e volta consertado
        long conserto = criar("/api/manutencoes", """
                {"ativoId": %d, "problema": "teclado falhando", "fornecedor": "Assistência Centro"}
                """.formatted(notebook));
        postar("/api/manutencoes/" + conserto + "/fechamento", "{\"resultado\": \"CONSERTADO\", \"custo\": 350}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.custo").value(350.00));

        // Emprestado de novo, quebra com a pessoa e vai direto para o conserto (escolha 1), que não resolve
        long segundo = criar("/api/emprestimos", emprestimo(notebook, ana));
        long semConserto = criar("/api/manutencoes", """
                {"ativoId": %d, "problema": "placa-mãe queimada"}
                """.formatted(notebook));
        mvc.perform(get("/api/emprestimos/{id}", segundo))
                .andExpect(jsonPath("$.observacaoDevolucao").value("foi para o conserto"));
        postar("/api/manutencoes/" + semConserto + "/fechamento", "{\"resultado\": \"SEM_CONSERTO\", \"custo\": 80}")
                .andExpect(status().isOk());

        // Fica baixado, e a baixa é definitiva (escolha 3)
        mvc.perform(get("/api/ativos/{id}", notebook))
                .andExpect(jsonPath("$.status").value("BAIXADO"))
                .andExpect(jsonPath("$.baixa.motivo").value("SEM_CONSERTO"));
        postar("/api/emprestimos", emprestimo(notebook, ana))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", endsWith("está baixado.")));

        // A linha do tempo, em ordem, com o custo dos dois consertos
        mvc.perform(get("/api/ativos/{id}/historico", notebook))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BAIXADO"))
                .andExpect(jsonPath("$.custoTotalConsertos").value(430.00))
                .andExpect(jsonPath("$.eventos[*].tipo").value(contains(
                        "CADASTRO",
                        "EMPRESTIMO", "FIM_DO_EMPRESTIMO",
                        "CONSERTO_ABERTO", "CONSERTO_FECHADO",
                        "EMPRESTIMO", "FIM_DO_EMPRESTIMO",
                        "CONSERTO_ABERTO", "CONSERTO_FECHADO",
                        "BAIXA")))
                .andExpect(jsonPath("$.eventos[4].descricao", containsString("custo de R$")))
                .andExpect(jsonPath("$.eventos[6].descricao").value("Fim do empréstimo de Ana Ciclo: foi para o conserto"))
                .andExpect(jsonPath("$.eventos[9].descricao").value("Baixa por falta de conserto"));

        // Com histórico, não se exclui: o caminho é a baixa
        mvc.perform(delete("/api/ativos/{id}", notebook))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", endsWith("dê baixa.")));
    }

    @Test
    void roubadoComAPessoaRecebeBaixaDireto() throws Exception { // escolha 2 do Ryan
        long notebook = novoNotebook("Notebook roubado");
        long joao = novaPessoa("João Roubo", "joao.roubo@empresa.com");
        long emprestimo = criar("/api/emprestimos", emprestimo(notebook, joao));

        postar("/api/ativos/" + notebook + "/baixa", "{\"motivo\": \"ROUBO\", \"observacao\": \"B.O. 123/2026\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BAIXADO"))
                .andExpect(jsonPath("$.baixa.motivo").value("ROUBO"))
                .andExpect(jsonPath("$.baixa.observacao").value("B.O. 123/2026"));
        mvc.perform(get("/api/emprestimos/{id}", emprestimo))
                .andExpect(jsonPath("$.devolvidoEm").isNotEmpty())
                .andExpect(jsonPath("$.observacaoDevolucao").value("não voltou (baixa por roubo)"));
        mvc.perform(get("/api/emprestimos").param("abertos", "true"))
                .andExpect(jsonPath("$.content[?(@.id == %d)]", emprestimo).value(empty()));
    }

    @Test
    void emprestimoVencidoApareceNosAtrasados() throws Exception {
        long notebook = novoNotebook("Notebook atrasado");
        long bia = novaPessoa("Bia Atraso", "bia.atraso@empresa.com");
        long emprestimo = criar("/api/emprestimos", emprestimo(notebook, bia));
        // A API não aceita devolução prevista no passado; o teste muda direto no banco para simular o vencimento
        jdbc.update("update emprestimo set devolucao_prevista = current_date - 3 where id = ?", emprestimo);

        mvc.perform(get("/api/emprestimos/atrasados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].atrasado", emprestimo).value(contains(true)));
    }

    // Mesmo tipo de consulta que deu o bug do bytea na fase 1 (filtro que pode vir nulo): só o Postgres de verdade prova
    @Test
    void listasComESemFiltro() throws Exception {
        long notebook = novoNotebook("Notebook das listas");
        novaPessoa("Lia Lista", "lia.lista@empresa.com");
        criar("/api/manutencoes", """
                {"ativoId": %d, "problema": "bateria estufada"}
                """.formatted(notebook));

        mvc.perform(get("/api/pessoas")).andExpect(status().isOk()).andExpect(jsonPath("$.page.totalElements").isNumber());
        mvc.perform(get("/api/pessoas").param("busca", "LIA.LISTA"))
                .andExpect(jsonPath("$.content[0].nome").value("Lia Lista"))
                .andExpect(jsonPath("$.page.totalElements").value(1));
        mvc.perform(get("/api/manutencoes").param("abertas", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.ativo.id == %d)].problema", notebook).value(contains("bateria estufada")));
        // Nas listas novas a ordem é fixa: um ?sort= com campo inventado é ignorado em vez de virar erro 500
        mvc.perform(get("/api/emprestimos").param("sort", "campoInventado")).andExpect(status().isOk());
        mvc.perform(get("/api/manutencoes").param("sort", "campoInventado")).andExpect(status().isOk());
    }

    // A página do item acha por aqui o empréstimo, a reserva ou o conserto que está aberto
    @Test
    void asListasFiltramPorItem() throws Exception {
        long notebook = novoNotebook("Notebook do filtro");
        long outro = novoNotebook("Outro notebook do filtro");
        long nina = novaPessoa("Nina Filtro", "nina.filtro@empresa.com");
        long devolvido = criar("/api/emprestimos", emprestimo(notebook, nina));
        postar("/api/emprestimos/" + devolvido + "/devolucao", "{}").andExpect(status().isOk());
        long aberto = criar("/api/emprestimos", emprestimo(notebook, nina));
        criar("/api/emprestimos", emprestimo(outro, nina));
        String item = String.valueOf(notebook);

        mvc.perform(get("/api/emprestimos").param("ativoId", item))
                .andExpect(jsonPath("$.content[*].id").value(contains((int) aberto, (int) devolvido)));
        mvc.perform(get("/api/emprestimos").param("ativoId", item).param("abertos", "true"))
                .andExpect(jsonPath("$.content[*].id").value(contains((int) aberto)));

        long conserto = criar("/api/manutencoes", "{\"ativoId\": %d, \"problema\": \"teclado\"}".formatted(notebook));
        criar("/api/manutencoes", "{\"ativoId\": %d, \"problema\": \"tela\"}".formatted(outro));
        mvc.perform(get("/api/manutencoes").param("ativoId", item).param("abertas", "true"))
                .andExpect(jsonPath("$.content[*].id").value(contains((int) conserto)));
        mvc.perform(get("/api/reservas").param("ativoId", item)).andExpect(jsonPath("$.content").value(empty()));
    }

    @Test
    void emailRepetidoComOutraCaixaDaConflito() throws Exception {
        novaPessoa("Duda", "duda.caixa@empresa.com");

        postar("/api/pessoas", "{\"nome\": \"Outra Duda\", \"email\": \"DUDA.Caixa@empresa.com\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe uma pessoa com o e-mail duda.caixa@empresa.com."));
    }

    // O teste de concorrência: 10 pedidos para o mesmo notebook no mesmo instante. Só um pode levar.
    @Test
    void dezPedidosJuntosParaOMesmoItemSoUmLeva() throws Exception {
        long notebook = novoNotebook("Notebook disputado");
        long caio = novaPessoa("Caio Disputa", "caio.disputa@empresa.com");
        String corpo = emprestimo(notebook, caio);
        CountDownLatch largada = new CountDownLatch(1);
        List<Integer> codigos = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
            List<Future<Integer>> respostas = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                respostas.add(pool.submit(() -> {
                    largada.await(); // todos esperam aqui e saem juntos
                    return postar("/api/emprestimos", corpo).andReturn().getResponse().getStatus();
                }));
            }
            largada.countDown();
            for (Future<Integer> resposta : respostas) {
                codigos.add(resposta.get(30, TimeUnit.SECONDS));
            }
        }

        assertThat(codigos).containsOnly(201, 409);
        assertThat(codigos).filteredOn(codigo -> codigo == 201).hasSize(1);
        Integer abertos = jdbc.queryForObject(
                "select count(*) from emprestimo where ativo_id = ? and devolvido_em is null", Integer.class, notebook);
        assertThat(abertos).isEqualTo(1);
    }
}
