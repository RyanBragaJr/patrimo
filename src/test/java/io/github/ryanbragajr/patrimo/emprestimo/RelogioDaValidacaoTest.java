package io.github.ryanbragajr.patrimo.emprestimo;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ryanbragajr.patrimo.ComoGestor;
import io.github.ryanbragajr.patrimo.ativo.AtivoResumo;
import io.github.ryanbragajr.patrimo.pessoa.PessoaResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** O relógio parado às 22h de 10/03 em São Paulo, que já é 11/03 no servidor (UTC): a validação tem de usar o de São Paulo. */
@WebMvcTest(EmprestimoController.class)
@Import(ComoGestor.class)
class RelogioDaValidacaoTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    EmprestimoService servico;

    @TestBean
    Clock relogio;

    static Clock relogio() {
        return Clock.fixed(Instant.parse("2026-03-11T01:00:00Z"), ZoneId.of("America/Sao_Paulo"));
    }

    @Test
    void depoisDas21hADevolucaoParaHojeAindaEhAceita() throws Exception {
        when(servico.emprestar(any())).thenReturn(new EmprestimoResponse(12L, new AtivoResumo(1L, "PAT-000001", "Notebook"),
                new PessoaResponse(5L, "Ana", "ana@empresa.com", null), Instant.now(relogio), LocalDate.of(2026, 3, 10),
                null, null, null, false));

        mvc.perform(post("/api/emprestimos").contentType(MediaType.APPLICATION_JSON).content(pedido("2026-03-10")))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/emprestimos").contentType(MediaType.APPLICATION_JSON).content(pedido("2026-03-09")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.devolucaoPrevista").exists());
    }

    private static String pedido(String devolucaoPrevista) {
        return "{\"ativoId\": 1, \"pessoaId\": 5, \"devolucaoPrevista\": \"%s\"}".formatted(devolucaoPrevista);
    }
}
