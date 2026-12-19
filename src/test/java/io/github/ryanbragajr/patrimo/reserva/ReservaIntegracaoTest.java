package io.github.ryanbragajr.patrimo.reserva;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.ryanbragajr.patrimo.ComoGestor;
import io.github.ryanbragajr.patrimo.TestcontainersConfiguration;
import io.github.ryanbragajr.patrimo.usuario.Conta;
import io.github.ryanbragajr.patrimo.usuario.Papel;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * As reservas de ponta a ponta, com o Postgres de verdade (é ele que guarda a exclusion constraint).
 * Os horários seguem o relógio de verdade, porque a política só aceita reservas de agora até 30 dias à frente.
 * Cada teste usa itens só seus: o banco é dividido com os testes das outras fases.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, ComoGestor.class})
class ReservaIntegracaoTest {

    private static final ZoneOffset SAO_PAULO = ZoneOffset.ofHours(-3);
    private static final OffsetDateTime AMANHA = OffsetDateTime.now(SAO_PAULO).plusDays(1).truncatedTo(ChronoUnit.DAYS);

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    private static OffsetDateTime amanhaAs(int hora, int minuto) {
        return AMANHA.withHour(hora).withMinute(minuto);
    }

    private ResultActions postar(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long criado(ResultActions resposta) throws Exception {
        String corpo = resposta.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(corpo, "$.id")).longValue();
    }

    private long novoReservavel(String nome) throws Exception {
        return criado(postar("/api/ativos", """
                {"nome": "%s", "categoriaId": 1, "dataAquisicao": "2025-03-10", "valorAquisicao": 4500.00,
                 "reservavel": true}
                """.formatted(nome)));
    }

    private long novaPessoa(String nome, String email) throws Exception {
        return criado(postar("/api/pessoas", """
                {"nome": "%s", "email": "%s"}
                """.formatted(nome, email)));
    }

    private ResultActions reservar(long ativoId, long pessoaId, OffsetDateTime inicio, OffsetDateTime fim)
            throws Exception {
        return postar("/api/reservas", """
                {"ativoId": %d, "pessoaId": %d, "inicio": "%s", "fim": "%s"}
                """.formatted(ativoId, pessoaId, inicio, fim));
    }

    @Test
    void oBancoBarraSozinhoAReservaDupla() throws Exception {
        long projetor = novoReservavel("Projetor da sala 1");
        long pessoa = novaPessoa("Rui Banco", "rui.banco@empresa.com");
        // Direto por SQL, sem passar pelo Java: nem a checagem do serviço nem a política entram aqui
        String inserir = """
                insert into reserva (ativo_id, pessoa_id, inicio, fim, bloqueado_ate)
                values (?, ?, ?::timestamptz, ?::timestamptz, ?::timestamptz)
                """;
        jdbc.update(inserir, projetor, pessoa, "2030-01-10 09:00-03", "2030-01-10 12:00-03", "2030-01-10 12:30-03");

        // Começa dentro da folga da primeira (12:00 + 30 min): o Postgres recusa, com o erro de exclusion constraint
        assertThatThrownBy(() -> jdbc.update(inserir, projetor, pessoa,
                "2030-01-10 12:15-03", "2030-01-10 14:00-03", "2030-01-10 14:30-03"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("reserva_sem_conflito")
                .rootCause()
                .satisfies(causa -> assertThat(((SQLException) causa).getSQLState()).isEqualTo("23P01"));

        // Exatamente quando a folga acaba, encaixa: o intervalo é [início, bloqueado_ate)
        jdbc.update(inserir, projetor, pessoa, "2030-01-10 12:30-03", "2030-01-10 14:00-03", "2030-01-10 14:30-03");
    }

    @Test
    void aFolgaDeTrintaMinutosValeEntreReservas() throws Exception { // escolha 3 do Ryan
        long notebook = novoReservavel("Notebook da sala de reunião");
        long ana = novaPessoa("Ana Folga", "ana.folga@empresa.com");
        long bia = novaPessoa("Bia Folga", "bia.folga@empresa.com");
        long caio = novaPessoa("Caio Folga", "caio.folga@empresa.com");

        long daAna = criado(reservar(notebook, ana, amanhaAs(9, 0), amanhaAs(12, 0)));
        criado(reservar(notebook, bia, amanhaAs(12, 30), amanhaAs(15, 0))); // começa quando a folga da Ana acaba

        reservar(notebook, caio, amanhaAs(12, 15), amanhaAs(14, 0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("cada reserva prende o item por mais 30 min")))
                .andExpect(jsonPath("$.conflito.id").value((int) daAna))
                .andExpect(jsonPath("$.conflito.pessoa.nome").value("Ana Folga"));

        // Cancelar devolve o horário
        mvc.perform(post("/api/reservas/{id}/cancelamento", daAna))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"));
        criado(reservar(notebook, caio, amanhaAs(9, 0), amanhaAs(11, 0)));
    }

    @Test
    void retirarEDevolverCedoLiberaORestoDoHorario() throws Exception {
        long notebook = novoReservavel("Notebook de viagem");
        long dani = novaPessoa("Dani Retirada", "dani.retirada@empresa.com");
        long edu = novaPessoa("Edu Retirada", "edu.retirada@empresa.com");
        OffsetDateTime agora = OffsetDateTime.now(SAO_PAULO);
        long reserva = criado(reservar(notebook, dani, agora, agora.plusHours(3)));

        mvc.perform(post("/api/reservas/{id}/retirada", reserva))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.retiradaEm").isNotEmpty());
        mvc.perform(get("/api/ativos/{id}", notebook)).andExpect(jsonPath("$.status").value("EM_USO"));
        // Enquanto está com a Dani, o horário dela continua preso
        reservar(notebook, edu, agora.plusHours(1), agora.plusHours(2)).andExpect(status().isConflict());

        postar("/api/reservas/" + reserva + "/devolucao", "{\"observacao\": \"voltou antes\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"));
        mvc.perform(get("/api/ativos/{id}", notebook)).andExpect(jsonPath("$.status").value("DISPONIVEL"));
        postar("/api/reservas/" + reserva + "/devolucao", "{}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("A reserva " + reserva + " já foi concluída."));
        // Devolvido cedo, o resto do horário ficou livre
        long doEdu = criado(reservar(notebook, edu, agora.plusHours(1), agora.plusHours(2)));
        mvc.perform(get("/api/reservas").param("ativas", "true").param("size", "100").param("sort", "campoInventado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == %d)]", doEdu).isNotEmpty())
                .andExpect(jsonPath("$.content[?(@.id == %d)]", reserva).isEmpty());
        mvc.perform(get("/api/reservas")).andExpect(status().isOk()).andExpect(jsonPath("$.page.totalElements").isNumber());

        mvc.perform(get("/api/ativos/{id}/historico", notebook))
                .andExpect(jsonPath("$.eventos[*].tipo").value(contains("CADASTRO", "RETIRADA", "FIM_DA_RESERVA")))
                .andExpect(jsonPath("$.eventos[1].descricao", startsWith("Retirado por Dani Retirada, reserva até ")))
                .andExpect(jsonPath("$.eventos[2].descricao").value("Fim da reserva de Dani Retirada: voltou antes"));
    }

    @Test
    void retiradoQueQuebraVaiParaOConsertoEAReservaFecha() throws Exception { // escolha 1 do Ryan, agora na reserva
        long notebook = novoReservavel("Notebook que caiu");
        long joana = novaPessoa("Joana Conserto", "joana.conserto@empresa.com");
        OffsetDateTime agora = OffsetDateTime.now(SAO_PAULO);
        long reserva = criado(reservar(notebook, joana, agora, agora.plusHours(2)));
        mvc.perform(post("/api/reservas/{id}/retirada", reserva)).andExpect(status().isOk());

        criado(postar("/api/manutencoes", "{\"ativoId\": %d, \"problema\": \"tela quebrada\"}".formatted(notebook)));

        mvc.perform(get("/api/reservas/{id}", reserva))
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.observacaoEncerramento").value("foi para o conserto"));
        // No mesmo instante, a devolução vem antes do conserto
        mvc.perform(get("/api/ativos/{id}/historico", notebook))
                .andExpect(jsonPath("$.eventos[*].tipo")
                        .value(contains("CADASTRO", "RETIRADA", "FIM_DA_RESERVA", "CONSERTO_ABERTO")))
                .andExpect(jsonPath("$.eventos[2].descricao").value("Fim da reserva de Joana Conserto: foi para o conserto"));
    }

    @Test
    void disponiveisContamAFolgaEAAgendaMostraOItem() throws Exception {
        long livre = novoReservavel("Notebook livre");
        long ocupado = novoReservavel("Notebook ocupado");
        long gil = novaPessoa("Gil Agenda", "gil.agenda@empresa.com");
        criado(reservar(ocupado, gil, amanhaAs(9, 0), amanhaAs(12, 0)));

        mvc.perform(get("/api/ativos/disponiveis").param("categoriaId", "1")
                        .param("inicio", amanhaAs(10, 0).toString()).param("fim", amanhaAs(11, 0).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)]", livre).isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == %d)]", ocupado).isEmpty());
        // Ainda dentro da folga, não aparece; quando ela acaba, aparece
        mvc.perform(get("/api/ativos/disponiveis")
                        .param("inicio", amanhaAs(12, 15).toString()).param("fim", amanhaAs(13, 0).toString()))
                .andExpect(jsonPath("$[?(@.id == %d)]", ocupado).isEmpty());
        mvc.perform(get("/api/ativos/disponiveis")
                        .param("inicio", amanhaAs(12, 30).toString()).param("fim", amanhaAs(13, 0).toString()))
                .andExpect(jsonPath("$[?(@.id == %d)]", ocupado).isNotEmpty());

        mvc.perform(get("/api/ativos/{id}/agenda", ocupado).param("de", AMANHA.toLocalDate().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].pessoa.nome").value(contains("Gil Agenda")));
        // Sem data, a agenda começa hoje; item que não existe é 404; intervalo ao contrário é 422
        mvc.perform(get("/api/ativos/{id}/agenda", ocupado)).andExpect(status().isOk());
        mvc.perform(get("/api/ativos/{id}/agenda", 999_999)).andExpect(status().isNotFound());
        mvc.perform(get("/api/ativos/disponiveis")
                        .param("inicio", amanhaAs(13, 0).toString()).param("fim", amanhaAs(12, 0).toString()))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void oColegaVeQuemReservouMasNaoOEmailNemAObservacao() throws Exception { // a lista de pessoas é só do gestor
        long sala = novoReservavel("Projetor da agenda");
        long lia = novaPessoa("Lia Dona", "lia.dona@empresa.com");
        long noe = novaPessoa("Noé Colega", "noe.colega@empresa.com");
        String pedido = """
                {"ativoId": %d, "pessoaId": %d, "inicio": "%s", "fim": "%s", "observacao": "Consulta médica"}
                """;
        criado(postar("/api/reservas", pedido.formatted(sala, lia, amanhaAs(9, 0), amanhaAs(10, 0))));
        Conta dona = new Conta(lia, "lia.dona@empresa.com", "x", Papel.COLABORADOR);
        Conta colega = new Conta(noe, "noe.colega@empresa.com", "x", Papel.COLABORADOR);

        mvc.perform(get("/api/ativos/{id}/agenda", sala).with(user(colega)))
                .andExpect(jsonPath("$[0].pessoa.nome").value("Lia Dona"))
                .andExpect(jsonPath("$[0].pessoa.email").isEmpty())
                .andExpect(jsonPath("$[0].observacao").isEmpty());
        // O aviso de horário ocupado também traz a reserva do outro
        mvc.perform(post("/api/reservas").with(user(colega)).contentType(MediaType.APPLICATION_JSON)
                        .content(pedido.formatted(sala, noe, amanhaAs(9, 0), amanhaAs(10, 0))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.conflito.pessoa.nome").value("Lia Dona"))
                .andExpect(jsonPath("$.conflito.pessoa.email").isEmpty())
                .andExpect(jsonPath("$.conflito.observacao").isEmpty());

        // Quem reservou e o gestor continuam vendo tudo
        mvc.perform(get("/api/ativos/{id}/agenda", sala).with(user(dona)))
                .andExpect(jsonPath("$[0].observacao").value("Consulta médica"));
        mvc.perform(get("/api/ativos/{id}/agenda", sala))
                .andExpect(jsonPath("$[0].pessoa.email").value("lia.dona@empresa.com"));
    }

    @Test
    void itemReservavelNaoSaiPorEmprestimoEABaixaCancelaAsReservas() throws Exception {
        long celular = novoReservavel("Celular do plantão");
        long hugo = novaPessoa("Hugo Plantão", "hugo.plantao@empresa.com");

        postar("/api/emprestimos", "{\"ativoId\": %d, \"pessoaId\": %d}".formatted(celular, hugo))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail", endsWith("ele sai por reserva, não por empréstimo.")));

        long futura = criado(reservar(celular, hugo, amanhaAs(9, 0), amanhaAs(10, 0)));
        postar("/api/ativos/" + celular + "/baixa", "{\"motivo\": \"PERDA\"}").andExpect(status().isOk());

        mvc.perform(get("/api/reservas/{id}", futura))
                .andExpect(jsonPath("$.status").value("CANCELADA"))
                .andExpect(jsonPath("$.observacaoEncerramento").value("o item recebeu baixa"));
        reservar(celular, hugo, amanhaAs(14, 0), amanhaAs(15, 0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", endsWith("está baixado.")));
    }

    // O teste de concorrência: 10 pedidos para o mesmo horário do mesmo item, no mesmo instante. Só um pode levar.
    @Test
    void dezPedidosJuntosParaOMesmoHorarioSoUmLeva() throws Exception {
        long notebook = novoReservavel("Notebook disputado na agenda");
        long iara = novaPessoa("Iara Disputa", "iara.disputa@empresa.com");
        CountDownLatch largada = new CountDownLatch(1);
        List<Integer> codigos = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
            List<Future<Integer>> respostas = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                respostas.add(pool.submit(() -> {
                    largada.await(); // todos esperam aqui e saem juntos
                    return reservar(notebook, iara, amanhaAs(14, 0), amanhaAs(16, 0))
                            .andReturn().getResponse().getStatus();
                }));
            }
            largada.countDown();
            for (Future<Integer> resposta : respostas) {
                codigos.add(resposta.get(30, TimeUnit.SECONDS));
            }
        }

        assertThat(codigos).containsOnly(201, 409);
        assertThat(codigos).filteredOn(codigo -> codigo == 201).hasSize(1);
        Integer ativas = jdbc.queryForObject(
                "select count(*) from reserva where ativo_id = ? and status = 'ATIVA'", Integer.class, notebook);
        assertThat(ativas).isEqualTo(1);
    }
}
