package io.github.ryanbragajr.patrimo.pessoa;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ryanbragajr.patrimo.ComoGestor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PessoaController.class)
@Import(ComoGestor.class)
class PessoaControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    PessoaService servico;

    @Test
    void criarDevolve201ComOEndereco() throws Exception {
        when(servico.criar(any())).thenReturn(new PessoaResponse(4L, "Ana Souza", "ana@empresa.com", "TI"));

        mvc.perform(post("/api/pessoas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"Ana Souza\", \"email\": \"ana@empresa.com\", \"setor\": \"TI\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/pessoas/4")));
    }

    @Test
    void emailInvalidoDa400EmPortugues() throws Exception {
        mvc.perform(post("/api/pessoas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"Ana\", \"email\": \"ana-sem-arroba\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.email").value("deve ser um endereço de e-mail bem formado"));
        verifyNoInteractions(servico);
    }
}
