package io.github.ryanbragajr.patrimo.hoje;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.ryanbragajr.patrimo.ComoGestor;
import io.github.ryanbragajr.patrimo.TestcontainersConfiguration;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * O painel do dia contra o Postgres de verdade. Os dados entram direto por SQL, com horários de qualquer dia (um
 * empréstimo vencido ontem não passa pela API), e cada item é só deste teste: o banco é o mesmo das outras classes.
 * shortcut: o "hoje" do teste é o do relógio real; rodar exatamente na meia-noite de São Paulo pode dar falso erro.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, ComoGestor.class})
class HojeIntegracaoTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    private final LocalDate hoje = LocalDate.now(SAO_PAULO);
    private long pessoa;

    private Instant em(int diasDeHoje, int hora, int minuto) {
        return hoje.plusDays(diasDeHoje).atTime(LocalTime.of(hora, minuto)).atZone(SAO_PAULO).toInstant();
    }

    private long ativo(String status) {
        return jdbc.queryForObject("""
                insert into ativo (nome, categoria_id, data_aquisicao, valor_aquisicao, status)
                values (?, (select id from categoria where nome = 'Notebook'), date '2025-01-10', 3000, ?) returning id
                """, Long.class, "Hoje " + UUID.randomUUID(), status);
    }

    private long emprestimo(Instant retiradoEm, LocalDate prevista) {
        return jdbc.queryForObject("""
                insert into emprestimo (ativo_id, pessoa_id, retirado_em, devolucao_prevista) values (?, ?, ?, ?) returning id
                """, Long.class, ativo("EM_USO"), pessoa, Timestamp.from(retiradoEm), prevista);
    }

    private long reserva(Instant inicio, Instant fim, String status, Instant retiradaEm, Instant encerradaEm) {
        return jdbc.queryForObject("""
                insert into reserva (ativo_id, pessoa_id, inicio, fim, bloqueado_ate, status, retirada_em, encerrada_em)
                values (?, ?, ?, ?, ?, ?, ?, ?) returning id
                """, Long.class, ativo("DISPONIVEL"), pessoa, Timestamp.from(inicio), Timestamp.from(fim),
                Timestamp.from(fim), status, retiradaEm == null ? null : Timestamp.from(retiradaEm),
                encerradaEm == null ? null : Timestamp.from(encerradaEm));
    }

    @Test
    void oPainelTrazOQueSaiEVoltaHojeEmOrdemDeHorario() throws Exception {
        pessoa = jdbc.queryForObject("insert into pessoa (nome, email) values ('Ana Painel', ?) returning id", Long.class,
                "ana.painel." + UUID.randomUUID() + "@empresa.com");

        long saiuHoje = emprestimo(em(0, 8, 10), hoje.plusDays(3));
        long saiuHojeSemPrazo = emprestimo(em(0, 8, 20), null);
        long venceHoje = emprestimo(em(-2, 9, 0), hoje);
        long venceuOntem = emprestimo(em(-5, 9, 0), hoje.minusDays(1));
        emprestimo(em(-5, 9, 0), hoje.plusDays(1)); // vence amanhã: fora

        long comecaHoje = reserva(em(0, 10, 0), em(0, 18, 0), "ATIVA", null, null);
        long terminaHoje = reserva(em(-1, 10, 0), em(0, 17, 0), "ATIVA", em(-1, 10, 5), null);
        long naoVoltou = reserva(em(-3, 10, 0), em(-1, 12, 0), "ATIVA", em(-3, 10, 5), null);
        long asOnzeEMeiaDaNoite = reserva(em(0, 23, 30), em(1, 1, 0), "ATIVA", null, null); // 02:30 de amanhã em UTC
        reserva(em(1, 0, 30), em(1, 2, 0), "ATIVA", null, null);                            // meia-noite e meia: amanhã
        reserva(em(1, 10, 0), em(1, 12, 0), "ATIVA", null, null);                           // amanhã: fora
        reserva(em(0, 11, 0), em(0, 12, 0), "CANCELADA", null, em(-1, 9, 0));               // cancelada: fora
        ativo("EM_MANUTENCAO");

        String resposta = mvc.perform(get("/api/hoje"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dia").value(hoje.toString()))
                .andReturn().getResponse().getContentAsString();

        List<Map<String, Object>> movimentos = JsonPath.read(resposta, "$.movimentos[?(@.pessoa.id == %d)]".formatted(pessoa));
        assertThat(movimentos).extracting(m -> m.get("id")).containsExactly(
                "R" + naoVoltou + "-D",           // devia ter voltado ontem ao meio-dia
                "E" + venceuOntem + "-D",         // prazo de ontem: o fim de ontem
                "E" + saiuHoje + "-S",            // 08:10
                "E" + saiuHojeSemPrazo + "-S",    // 08:20, e sem devolução (não tem prazo)
                "R" + comecaHoje + "-S",          // 10:00, e sem devolução (ainda não saiu)
                "R" + terminaHoje + "-D",         // 17:00
                "R" + asOnzeEMeiaDaNoite + "-S",  // 23:30 ainda é hoje em São Paulo
                "E" + venceHoje + "-D");          // prazo de hoje: o fim do dia

        Map<String, Object> terminando = movimentos.get(5);
        assertThat(terminando).containsEntry("origem", "RESERVA").containsEntry("tipo", "DEVOLUCAO")
                .containsEntry("feitoEm", null).containsEntry("prazo", null);
        assertThat(movimentos.get(7)).containsEntry("prazo", hoje.toString()).containsEntry("previsto", null);
        assertThat(movimentos.get(2)).extracting("feitoEm").isNotNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> item = (Map<String, Object>) movimentos.get(0).get("item");
        assertThat(item).containsKeys("codigo", "nome", "categoria", "placa").containsEntry("categoria", "Notebook");
        assertThat(((Number) JsonPath.read(resposta, "$.noConserto")).longValue()).isPositive();
        assertThat(Set.copyOf(movimentos)).hasSameSizeAs(movimentos);
    }

    @Test
    void oQrAchaOItemPeloCodigo() throws Exception {
        long id = ativo("DISPONIVEL");
        String codigo = jdbc.queryForObject("select codigo from ativo where id = ?", String.class, id);

        mvc.perform(get("/api/ativos/codigo/" + codigo.toLowerCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.codigo").value(codigo));
        mvc.perform(get("/api/ativos/codigo/PAT-999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Nenhum item com o código PAT-999999."));
    }
}
