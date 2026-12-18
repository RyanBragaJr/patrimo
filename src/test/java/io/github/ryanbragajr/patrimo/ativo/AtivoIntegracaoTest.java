package io.github.ryanbragajr.patrimo.ativo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.ryanbragajr.patrimo.ComoGestor;
import io.github.ryanbragajr.patrimo.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * O caminho inteiro, de ponta a ponta: HTTP, serviço, Hibernate, Flyway e um Postgres de verdade (Testcontainers).
 * Os testes dividem o mesmo banco, então cada um usa nomes e placas só seus.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, ComoGestor.class})
class AtivoIntegracaoTest {

    // Ids na ordem do INSERT da migração V1
    private static final int NOTEBOOK = 1;
    private static final int CARRO = 7;

    @Autowired
    MockMvc mvc;

    private String json(String nome, int categoriaId, String placa) {
        String campoPlaca = placa == null ? "" : ", \"placa\": \"" + placa + "\"";
        return """
                {"nome": "%s", "categoriaId": %d, "dataAquisicao": "2025-03-10", "valorAquisicao": 4500.00%s}
                """.formatted(nome, categoriaId, campoPlaca);
    }

    private long criar(String nome, int categoriaId, String placa) throws Exception {
        String resposta = mvc.perform(post("/api/ativos").contentType(MediaType.APPLICATION_JSON)
                        .content(json(nome, categoriaId, placa)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    @Test
    void listaAsCategoriasDasMigracoes() throws Exception { // 8 da V1 e 15 da V6
        mvc.perform(get("/api/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(23))
                .andExpect(jsonPath("$[?(@.nome == 'Carro')].exigePlaca").value(true))
                .andExpect(jsonPath("$[?(@.nome == 'Caminhão')].exigePlaca").value(true))
                .andExpect(jsonPath("$[?(@.nome == 'Empilhadeira')].exigePlaca").value(false));
    }

    @Test
    void cadastraComCodigoPatrimonialGeradoPeloBanco() throws Exception {
        long id = criar("Notebook da recepção", NOTEBOOK, null);

        mvc.perform(get("/api/ativos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo", matchesPattern("PAT-\\d{6}")))
                .andExpect(jsonPath("$.status").value("DISPONIVEL"))
                .andExpect(jsonPath("$.categoria.nome").value("Notebook"))
                .andExpect(jsonPath("$.criadoEm").isNotEmpty());
    }

    @Test
    void placaEntraPadronizadaENaoSeRepete() throws Exception {
        long id = criar("Carro da diretoria", CARRO, "rio-2a18");

        mvc.perform(get("/api/ativos/{id}", id)).andExpect(jsonPath("$.placa").value("RIO2A18"));
        mvc.perform(post("/api/ativos").contentType(MediaType.APPLICATION_JSON)
                        .content(json("Outro carro", CARRO, "RIO2A18")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe um ativo com a placa RIO2A18."));
    }

    @Test
    void filtraEPagina() throws Exception {
        for (int i = 1; i <= 3; i++) {
            criar("Projetor-filtro " + i, NOTEBOOK, null);
        }

        mvc.perform(get("/api/ativos").param("busca", "PROJETOR-FILTRO").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2));
        mvc.perform(get("/api/ativos").param("busca", "projetor-filtro").param("categoriaId", String.valueOf(CARRO)))
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    // Para o item cuja etiqueta sumiu: o número de série vem gravado de fábrica
    @Test
    void achaPeloNumeroDeSerie() throws Exception {
        mvc.perform(post("/api/ativos").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome": "Notebook sem etiqueta", "categoriaId": 1, "numeroSerie": "BR-7Q2X-SERIE",
                         "dataAquisicao": "2025-03-10", "valorAquisicao": 4500.00}
                        """))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/ativos").param("busca", "7q2x-serie"))
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].nome").value("Notebook sem etiqueta"));
    }

    // Pegou um bug: sem busca, o parâmetro nulo ia como bytea e o Postgres devolvia erro (500)
    @Test
    void listaSemNenhumFiltro() throws Exception {
        criar("Item da lista sem filtro", NOTEBOOK, null);

        mvc.perform(get("/api/ativos").param("sort", "nome"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").isNumber());
    }

    @Test
    void valorSaiSempreComDuasCasas() throws Exception {
        String resposta = mvc.perform(post("/api/ativos").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome": "Geladeira da copa", "categoriaId": 6, "dataAquisicao": "2024-01-15", "valorAquisicao": 3200}
                        """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        assertThat(resposta).contains("\"valorAquisicao\":3200.00");
    }

    @Test
    void editaEExclui() throws Exception {
        long id = criar("Cadeira errada", NOTEBOOK, null);

        mvc.perform(put("/api/ativos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(json("Notebook certo", NOTEBOOK, null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Notebook certo"));
        mvc.perform(delete("/api/ativos/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/ativos/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void ordenarPorCampoQueNaoExisteDa400() throws Exception {
        mvc.perform(get("/api/ativos").param("sort", "campoInventado"))
                .andExpect(status().isBadRequest());
    }
}
