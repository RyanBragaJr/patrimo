package io.github.ryanbragajr.patrimo.emprestimo;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ryanbragajr.patrimo.ComoGestor;
import io.github.ryanbragajr.patrimo.ativo.AtivoResumo;
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.pessoa.PessoaResponse;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(EmprestimoController.class)
@Import(ComoGestor.class)
class EmprestimoControllerTest {

    private static final String PEDIDO = """
            {"ativoId": 1, "pessoaId": 5}
            """;

    @Autowired
    MockMvc mvc;

    @MockitoBean
    EmprestimoService servico;

    private static EmprestimoResponse resposta(long id) {
        return new EmprestimoResponse(id, new AtivoResumo(1L, "PAT-000001", "Notebook Dell"),
                new PessoaResponse(5L, "Ana Souza", "ana@empresa.com", null), Instant.now(), null, null, null, null, false);
    }

    @Test
    void emprestarDevolve201ComOEndereco() throws Exception {
        when(servico.emprestar(any())).thenReturn(resposta(12L));

        mvc.perform(post("/api/emprestimos").contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/emprestimos/12")))
                .andExpect(jsonPath("$.ativo.codigo").value("PAT-000001"));
    }

    @Test
    void semItemNemPessoaEDataNoPassadoDa400() throws Exception {
        mvc.perform(post("/api/emprestimos").contentType(MediaType.APPLICATION_JSON).content("""
                        {"devolucaoPrevista": "2020-01-01"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.ativoId").exists())
                .andExpect(jsonPath("$.campos.pessoaId").exists())
                .andExpect(jsonPath("$.campos.devolucaoPrevista").exists());
        verifyNoInteractions(servico);
    }

    @Test
    void devolucaoNaoPrecisaDeCorpo() throws Exception {
        when(servico.devolver(12L, null)).thenReturn(resposta(12L));

        mvc.perform(post("/api/emprestimos/12/devolucao")).andExpect(status().isOk());
        verify(servico).devolver(12L, null);
    }

    @Test
    void itemQueMudouNoMeioDoCaminhoDa409() throws Exception {
        when(servico.emprestar(any())).thenThrow(new ObjectOptimisticLockingFailureException("Ativo", 1L));

        mvc.perform(post("/api/emprestimos").contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("O item mudou enquanto você mexia nele. Carregue de novo e tente outra vez."));
    }

    @Test
    void itemOcupadoDa409() throws Exception {
        when(servico.emprestar(any())).thenThrow(new ConflitoException("Não dá para emprestar: o PAT-000001 está em uso."));

        mvc.perform(post("/api/emprestimos").contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Não dá para emprestar: o PAT-000001 está em uso."));
    }
}
