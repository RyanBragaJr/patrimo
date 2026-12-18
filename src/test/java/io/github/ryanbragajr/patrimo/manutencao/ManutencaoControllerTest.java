package io.github.ryanbragajr.patrimo.manutencao;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ryanbragajr.patrimo.ComoGestor;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ManutencaoController.class)
@Import(ComoGestor.class)
class ManutencaoControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ManutencaoService servico;

    @Test
    void resultadoQueNaoExisteDa400() throws Exception {
        mvc.perform(post("/api/manutencoes/9/fechamento").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resultado\": \"QUEBRADO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        "O corpo da requisição não é um JSON válido ou tem um campo com o tipo errado."));
        verifyNoInteractions(servico);
    }

    @Test
    void semResultadoECustoNegativoDa400() throws Exception {
        mvc.perform(post("/api/manutencoes/9/fechamento").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"custo\": -10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.resultado").exists())
                .andExpect(jsonPath("$.campos.custo").exists());
        verifyNoInteractions(servico);
    }

    @Test
    void consertoQueNaoExisteDa404() throws Exception {
        when(servico.fechar(eq(99L), any())).thenThrow(new NaoEncontradoException("Conserto 99 não encontrado."));

        mvc.perform(post("/api/manutencoes/99/fechamento").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resultado\": \"CONSERTADO\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Conserto 99 não encontrado."));
    }
}
