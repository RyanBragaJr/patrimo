package io.github.ryanbragajr.patrimo.depreciacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.ryanbragajr.patrimo.ComoGestor;
import io.github.ryanbragajr.patrimo.TestcontainersConfiguration;
import io.github.ryanbragajr.patrimo.etiqueta.LeitorDeEtiqueta;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Depreciação, CSV e etiqueta de ponta a ponta, com o Postgres de verdade.
 * Cada teste usa itens só seus: o banco é dividido com os testes das outras fases.
 * Categorias da V1: 1 Notebook, 5 Móveis, 6 Eletrodoméstico.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, ComoGestor.class})
class DepreciacaoIntegracaoTest {

    private static final LocalDate HOJE = LocalDate.now(ZoneId.of("America/Sao_Paulo"));

    @Autowired
    MockMvc mvc;

    private ResultActions postar(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions colocar(String url, String json) throws Exception {
        return mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    /** Cria o item e devolve o JSON da resposta. */
    private String novoItem(String nome, int categoriaId, String compra, String custo) throws Exception {
        return postar("/api/ativos", """
                {"nome": "%s", "categoriaId": %d, "dataAquisicao": "%s", "valorAquisicao": %s}
                """.formatted(nome.replace("\"", "\\\""), categoriaId, compra, custo))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static long id(String json) {
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private static String codigo(String json) {
        return JsonPath.read(json, "$.codigo");
    }

    private String csv(LocalDate em) throws Exception {
        return mvc.perform(get("/api/relatorios/patrimonio.csv").param("em", em.toString()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void asCategoriasComecamComATabelaDaReceita() throws Exception {
        mvc.perform(get("/api/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.nome == 'Notebook')].vidaUtilMeses").value(60))
                .andExpect(jsonPath("$[?(@.nome == 'TV')].vidaUtilMeses").value(60))
                .andExpect(jsonPath("$[?(@.nome == 'Impressora')].vidaUtilMeses").value(120))
                .andExpect(jsonPath("$[?(@.nome == 'Moto')].vidaUtilMeses").value(48))
                // As da V6, uma de cada prazo
                .andExpect(jsonPath("$[?(@.nome == 'Caminhão')].vidaUtilMeses").value(48))
                .andExpect(jsonPath("$[?(@.nome == 'Ferramenta elétrica')].vidaUtilMeses").value(60))
                .andExpect(jsonPath("$[?(@.nome == 'Ar-condicionado')].vidaUtilMeses").value(120))
                .andExpect(jsonPath("$[?(@.nome == 'Carro')].valorResidualPct").value(0.0));
    }

    @Test
    void depreciacaoDeUmNotebook() throws Exception {
        long notebook = id(novoItem("Notebook da contabilidade", 1, "2026-03-15", "6000.00"));

        mvc.perform(get("/api/ativos/{id}/depreciacao", notebook).param("em", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vidaUtilMeses").value(60))
                .andExpect(jsonPath("$.mesesDepreciados").value(10))
                .andExpect(jsonPath("$.acumulada").value(1000.00))
                .andExpect(jsonPath("$.valorContabil").value(5000.00));
        mvc.perform(get("/api/ativos/{id}/depreciacao", notebook)).andExpect(jsonPath("$.em").value(HOJE.toString()));
        mvc.perform(get("/api/ativos/{id}/depreciacao", 999_999)).andExpect(status().isNotFound());
    }

    @Test
    void editarACategoriaMudaAConta() throws Exception {
        long geladeira = id(novoItem("Geladeira da copa", 6, "2026-01-05", "3000.00"));
        try {
            // 120 meses e 0%: 3.000 × 12 ÷ 120
            mvc.perform(get("/api/ativos/{id}/depreciacao", geladeira).param("em", "2026-12-31"))
                    .andExpect(jsonPath("$.acumulada").value(300.00));

            colocar("/api/categorias/6/depreciacao", "{\"vidaUtilMeses\": 60, \"valorResidualPct\": 10}")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.vidaUtilMeses").value(60));

            // 60 meses e 10%: residual de 300, e (3.000 − 300) × 12 ÷ 60
            mvc.perform(get("/api/ativos/{id}/depreciacao", geladeira).param("em", "2026-12-31"))
                    .andExpect(jsonPath("$.valorResidual").value(300.00))
                    .andExpect(jsonPath("$.acumulada").value(540.00))
                    .andExpect(jsonPath("$.valorContabil").value(2460.00));
        } finally {
            // Devolve a categoria como a V4 deixou: os outros testes contam com ela
            colocar("/api/categorias/6/depreciacao", "{\"vidaUtilMeses\": 120, \"valorResidualPct\": 0}")
                    .andExpect(status().isOk());
        }

        colocar("/api/categorias/6/depreciacao", "{\"vidaUtilMeses\": 0, \"valorResidualPct\": 150}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.vidaUtilMeses").exists())
                .andExpect(jsonPath("$.campos.valorResidualPct").exists());
        colocar("/api/categorias/999/depreciacao", "{\"vidaUtilMeses\": 60, \"valorResidualPct\": 0}")
                .andExpect(status().isNotFound());
    }

    @Test
    void aBaixaCongelaAConta() throws Exception {
        long vendido = id(novoItem("Notebook vendido", 1, "2025-01-10", "6000.00"));
        postar("/api/ativos/" + vendido + "/baixa", "{\"motivo\": \"VENDA\"}").andExpect(status().isOk());

        // Pedindo a posição em 2030, a conta para hoje, o dia da baixa
        int meses = (int) Math.min(60, ChronoUnit.MONTHS.between(YearMonth.of(2025, 1), YearMonth.from(HOJE)) + 1);
        mvc.perform(get("/api/ativos/{id}/depreciacao", vendido).param("em", "2030-01-01"))
                .andExpect(jsonPath("$.em").value(HOJE.toString()))
                .andExpect(jsonPath("$.mesesDepreciados").value(meses));
    }

    @Test
    void oCsvTrazOPatrimonioDaData() throws Exception {
        String mesa = codigo(novoItem("Mesa; com \"aspas\"", 5, "2026-06-10", "1500.00"));
        String baixado = novoItem("Cadeira quebrada", 5, "2026-06-01", "400.00");
        postar("/api/ativos/" + id(baixado) + "/baixa", "{\"motivo\": \"DESCARTE\"}").andExpect(status().isOk());

        // Comprada em 10/06: ainda não existia em 09/06
        assertThat(csv(LocalDate.of(2026, 6, 9))).doesNotContain(mesa);
        // Em 30/06: 1 mês de 120 (1.500 ÷ 120 = 12,50), com o nome entre aspas por causa do ";"
        assertThat(csv(LocalDate.of(2026, 6, 30)))
                .startsWith("\uFEFFCódigo;Nome;")
                .contains(mesa + ";\"Mesa; com \"\"aspas\"\"\";Móveis;10/06/2026;1500,00;120;1;12,50;1487,50\r\n");
        // A cadeira foi baixada hoje: estava no patrimônio ontem, não está mais hoje
        assertThat(csv(HOJE.minusDays(1))).contains(codigo(baixado));
        assertThat(csv(HOJE)).doesNotContain(codigo(baixado));

        mvc.perform(get("/api/relatorios/patrimonio.csv"))
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(content().string(not(containsString("PAT-999999"))));
    }

    @Test
    void aEtiquetaDoItemLeOLinkDoCodigo() throws Exception {
        String impressora = novoItem("Impressora do RH", 4, "2026-02-02", "2300.00");

        String svg = mvc.perform(get("/api/ativos/{id}/etiqueta.svg", id(impressora)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/svg+xml"))
                .andReturn().getResponse().getContentAsString();

        assertThat(LeitorDeEtiqueta.qr(svg)).isEqualTo("http://localhost:8093/a/" + codigo(impressora));
        mvc.perform(get("/api/ativos/{id}/etiqueta.svg", 999_999)).andExpect(status().isNotFound());
    }
}
