package io.github.ryanbragajr.patrimo.ativo;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ryanbragajr.patrimo.ComoGestor;
import io.github.ryanbragajr.patrimo.categoria.CategoriaResponse;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Só a camada HTTP: rotas, validação e formato dos erros. O serviço é um dublê. */
@WebMvcTest(AtivoController.class)
@Import(ComoGestor.class)
class AtivoControllerTest {

    private static final String NOTEBOOK_VALIDO = """
            {"nome": "Notebook Dell", "categoriaId": 1, "dataAquisicao": "2025-03-10", "valorAquisicao": 4500.00}
            """;

    @Autowired
    MockMvc mvc;

    @MockitoBean
    AtivoService servico;

    @Test
    void criarDevolve201ComOEnderecoDoNovoAtivo() throws Exception {
        when(servico.criar(any())).thenReturn(new AtivoResponse(5L, "PAT-000005", "Notebook Dell",
                new CategoriaResponse(1L, "Notebook", false, 60, BigDecimal.ZERO), null, null, null, null,
                LocalDate.of(2025, 3, 10), new BigDecimal("4500.00"), StatusAtivo.DISPONIVEL, false, null, Instant.now(), null));

        mvc.perform(post("/api/ativos").contentType(MediaType.APPLICATION_JSON).content(NOTEBOOK_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/ativos/5")))
                .andExpect(jsonPath("$.codigo").value("PAT-000005"));
    }

    @Test
    void camposInvalidosDao400ComCadaCampoEmPortugues() throws Exception {
        mvc.perform(post("/api/ativos").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nome": " ", "valorAquisicao": -1, "dataAquisicao": "2999-01-01"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Há campos inválidos na requisição."))
                .andExpect(jsonPath("$.campos.nome").value("não deve estar em branco"))
                .andExpect(jsonPath("$.campos.categoriaId").exists())
                .andExpect(jsonPath("$.campos.dataAquisicao").exists())
                .andExpect(jsonPath("$.campos.valorAquisicao").exists());
        verifyNoInteractions(servico);
    }

    @Test
    void jsonQuebradoDa400() throws Exception {
        mvc.perform(post("/api/ativos").contentType(MediaType.APPLICATION_JSON).content("{\"nome\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        "O corpo da requisição não é um JSON válido ou tem um campo com o tipo errado."));
    }

    @Test
    void ativoQueNaoExisteDa404() throws Exception {
        when(servico.buscar(99L)).thenThrow(new NaoEncontradoException("Ativo 99 não encontrado."));

        mvc.perform(get("/api/ativos/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Ativo 99 não encontrado."));
    }

    @Test
    void regraDeNegocioDa422() throws Exception {
        when(servico.criar(any())).thenThrow(new RegraVioladaException("A categoria Notebook não tem placa."));

        mvc.perform(post("/api/ativos").contentType(MediaType.APPLICATION_JSON).content(NOTEBOOK_VALIDO))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("A categoria Notebook não tem placa."));
    }

    @Test
    void ordenarPorCampoForaDaListaDa400() throws Exception {
        mvc.perform(get("/api/ativos").param("sort", "categoria.id"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(startsWith("Não dá para ordenar por 'categoria.id'.")));
        verifyNoInteractions(servico);
    }

    @Test
    void statusQueNaoExisteNoFiltroDa400() throws Exception {
        mvc.perform(get("/api/ativos").param("status", "QUEBRADO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O valor 'QUEBRADO' não serve para 'status'."));
        verifyNoInteractions(servico);
    }
}
