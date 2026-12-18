package io.github.ryanbragajr.patrimo.reserva;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ryanbragajr.patrimo.ComoGestor;
import io.github.ryanbragajr.patrimo.ativo.AtivoResumo;
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.pessoa.PessoaResponse;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReservaController.class)
@Import(ComoGestor.class)
class ReservaControllerTest {

    private static final String PEDIDO = """
            {"ativoId": 7, "pessoaId": 5, "inicio": "2026-12-18T09:00-03:00", "fim": "2026-12-18T12:00-03:00"}
            """;

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ReservaService servico;

    private static ReservaResponse resposta(long id, String pessoa) {
        return new ReservaResponse(id, new AtivoResumo(7L, "PAT-000007", "Gol da frota"),
                new PessoaResponse(5L, pessoa, "pessoa@empresa.com", null),
                Instant.parse("2026-12-18T12:00:00Z"), Instant.parse("2026-12-18T15:00:00Z"),
                StatusReserva.ATIVA, null, null, null, null, false);
    }

    @Test
    void reservarDevolve201ComOEndereco() throws Exception {
        when(servico.reservar(any(), any())).thenReturn(resposta(30L, "Ana Souza"));

        mvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/reservas/30")));
    }

    @Test
    void camposObrigatoriosFaltandoDao400() throws Exception {
        mvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.ativoId").exists())
                .andExpect(jsonPath("$.campos.pessoaId").exists())
                .andExpect(jsonPath("$.campos.inicio").exists())
                .andExpect(jsonPath("$.campos.fim").exists());
        verifyNoInteractions(servico);
    }

    @Test
    void horarioSemFusoDa400() throws Exception {
        mvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON)
                        .content(PEDIDO.replace("09:00-03:00", "09:00")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(servico);
    }

    @Test
    void horarioOcupadoDa409ComAReservaQueOcupa() throws Exception {
        when(servico.reservar(any(), any())).thenThrow(
                new ConflitoException("O PAT-000007 já está reservado de 18/12 às 07:00 a 18/12 às 08:45.",
                        resposta(15L, "Bia Lima")));

        mvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("O PAT-000007 já está reservado de 18/12 às 07:00 a 18/12 às 08:45."))
                .andExpect(jsonPath("$.conflito.id").value(15))
                .andExpect(jsonPath("$.conflito.pessoa.nome").value("Bia Lima"));
    }

    @Test
    void disponiveisLeOHorarioComFusoDaUrl() throws Exception {
        when(servico.disponiveis(eq(7L), eq(OffsetDateTime.parse("2026-12-18T09:00-03:00")),
                eq(OffsetDateTime.parse("2026-12-18T12:00-03:00")))).thenReturn(List.of());

        mvc.perform(get("/api/ativos/disponiveis")
                        .param("inicio", "2026-12-18T09:00-03:00")
                        .param("fim", "2026-12-18T12:00-03:00")
                        .param("categoriaId", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
