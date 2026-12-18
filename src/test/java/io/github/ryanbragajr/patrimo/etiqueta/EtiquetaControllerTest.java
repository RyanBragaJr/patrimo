package io.github.ryanbragajr.patrimo.etiqueta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ryanbragajr.patrimo.ComoGestor;
import io.github.ryanbragajr.patrimo.ativo.AtivoResponse;
import io.github.ryanbragajr.patrimo.ativo.AtivoService;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(EtiquetaController.class)
@Import(ComoGestor.class)
class EtiquetaControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    AtivoService ativos;

    @Test
    void devolveUmSvgComOLinkDoCodigo() throws Exception {
        when(ativos.buscar(7L)).thenReturn(new AtivoResponse(7L, "PAT-000007", "Gol da frota",
                null, null, null, null, null, null, null, null, true, null, null, null));

        String svg = mvc.perform(get("/api/ativos/7/etiqueta.svg"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/svg+xml"))
                .andReturn().getResponse().getContentAsString();

        // O endereço vem do application.properties
        assertThat(LeitorDeEtiqueta.qr(svg)).isEqualTo("http://localhost:8093/a/PAT-000007");
    }

    @Test
    void itemQueNaoExisteDa404() throws Exception {
        when(ativos.buscar(99L)).thenThrow(new NaoEncontradoException("Ativo 99 não encontrado."));

        mvc.perform(get("/api/ativos/99/etiqueta.svg")).andExpect(status().isNotFound());
    }
}
