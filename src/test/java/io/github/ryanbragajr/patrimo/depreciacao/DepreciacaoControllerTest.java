package io.github.ryanbragajr.patrimo.depreciacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ryanbragajr.patrimo.ComoGestor;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DepreciacaoController.class)
@Import(ComoGestor.class)
class DepreciacaoControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    DepreciacaoService servico;

    @Test
    void depreciacaoDoItemNaData() throws Exception {
        when(servico.doAtivo(3L, LocalDate.of(2026, 12, 31))).thenReturn(new DepreciacaoResponse(
                LocalDate.of(2026, 12, 31), new BigDecimal("6000.00"), 60, new BigDecimal("0.00"), 10,
                new BigDecimal("1000.00"), new BigDecimal("5000.00")));

        mvc.perform(get("/api/ativos/3/depreciacao").param("em", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.em").value("2026-12-31"))
                .andExpect(jsonPath("$.mesesDepreciados").value(10))
                .andExpect(jsonPath("$.valorContabil").value(5000.00));
    }

    @Test
    void dataForaDoPadraoDa400() throws Exception {
        mvc.perform(get("/api/ativos/3/depreciacao").param("em", "31/12/2026")).andExpect(status().isBadRequest());

        verifyNoInteractions(servico);
    }

    @Test
    void csvVemComoArquivoEmUtf8ComBom() throws Exception {
        when(servico.patrimonioCsv(null)).thenReturn(
                new DepreciacaoService.Relatorio(LocalDate.of(2026, 12, 17), "\uFEFFCódigo;Nome\r\n"));

        byte[] corpo = mvc.perform(get("/api/relatorios/patrimonio.csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"patrimonio-2026-12-17.csv\""))
                .andReturn().getResponse().getContentAsByteArray();

        // EF BB BF é o BOM em UTF-8: é por ele que o Excel sabe que "Código" tem acento
        assertThat(Arrays.copyOf(corpo, 3)).containsExactly(0xEF, 0xBB, 0xBF);
        assertThat(new String(corpo, StandardCharsets.UTF_8)).isEqualTo("\uFEFFCódigo;Nome\r\n");
    }
}
