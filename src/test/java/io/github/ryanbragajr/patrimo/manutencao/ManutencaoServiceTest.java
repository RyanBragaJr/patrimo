package io.github.ryanbragajr.patrimo.manutencao;

import static io.github.ryanbragajr.patrimo.ativo.StatusAtivo.BAIXADO;
import static io.github.ryanbragajr.patrimo.ativo.StatusAtivo.DISPONIVEL;
import static io.github.ryanbragajr.patrimo.ativo.StatusAtivo.EM_MANUTENCAO;
import static io.github.ryanbragajr.patrimo.ativo.StatusAtivo.EM_USO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.ryanbragajr.patrimo.ativo.Ativo;
import io.github.ryanbragajr.patrimo.ativo.AtivoDeTeste;
import io.github.ryanbragajr.patrimo.ativo.AtivoRepository;
import io.github.ryanbragajr.patrimo.ativo.MotivoBaixa;
import io.github.ryanbragajr.patrimo.emprestimo.Emprestimo;
import io.github.ryanbragajr.patrimo.emprestimo.EmprestimoRepository;
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.pessoa.Pessoa;
import io.github.ryanbragajr.patrimo.reserva.ReservaService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ManutencaoServiceTest {

    private static final Instant AGORA = Instant.parse("2026-03-10T13:00:00Z");

    @Mock
    ManutencaoRepository manutencoes;

    @Mock
    AtivoRepository ativos;

    @Mock
    EmprestimoRepository emprestimos;

    @Mock
    ReservaService reservas;

    ManutencaoService servico;

    @BeforeEach
    void montar() {
        servico = new ManutencaoService(manutencoes, ativos, emprestimos, reservas, Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    private static Manutencao consertoDe(Ativo ativo) {
        return new Manutencao(ativo, AGORA.minus(Duration.ofDays(4)), "não liga", null);
    }

    @Test
    void itemEmprestadoVaiDiretoParaOConsertoEOEmprestimoFecha() { // escolha 1 do Ryan
        Ativo notebook = AtivoDeTeste.com(1L, EM_USO);
        Emprestimo aberto = new Emprestimo(notebook, new Pessoa(), AGORA.minus(Duration.ofDays(2)), null, null);
        when(ativos.findById(1L)).thenReturn(Optional.of(notebook));
        when(emprestimos.findByAtivoIdAndDevolvidoEmIsNull(1L)).thenReturn(Optional.of(aberto));
        when(manutencoes.save(any())).thenAnswer(chamada -> chamada.getArgument(0));

        ManutencaoResponse conserto = servico.abrir(new ManutencaoRequest(1L, " tela trincada ", "  "));

        assertThat(notebook.getStatus()).isEqualTo(EM_MANUTENCAO);
        assertThat(aberto.getDevolvidoEm()).isEqualTo(AGORA);
        assertThat(aberto.getObservacaoDevolucao()).isEqualTo("foi para o conserto");
        assertThat(conserto.problema()).isEqualTo("tela trincada");
        assertThat(conserto.fornecedor()).isNull();
        verify(reservas).encerrarRetirada(notebook, "foi para o conserto", AGORA); // item reservável retirado: mesma regra
    }

    @Test
    void itemBaixadoNaoVaiParaOConserto() {
        when(ativos.findById(1L)).thenReturn(Optional.of(AtivoDeTeste.com(1L, BAIXADO)));

        assertThatThrownBy(() -> servico.abrir(new ManutencaoRequest(1L, "não liga", null)))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Não dá para abrir conserto: o PAT-000001 está baixado.");
        verify(manutencoes, never()).save(any());
    }

    @Test
    void consertadoVoltaADisponivelComOCustoEmDuasCasas() {
        Ativo tv = AtivoDeTeste.com(3L, EM_MANUTENCAO);
        when(manutencoes.findById(9L)).thenReturn(Optional.of(consertoDe(tv)));

        ManutencaoResponse fechado = servico.fechar(9L, new FechamentoRequest(ResultadoManutencao.CONSERTADO, new BigDecimal("350")));

        assertThat(tv.getStatus()).isEqualTo(DISPONIVEL);
        assertThat(fechado.fechadaEm()).isEqualTo(AGORA);
        assertThat(fechado.custo()).hasToString("350.00");
    }

    @Test
    void semConsertoDaBaixaNoItem() {
        Ativo tv = AtivoDeTeste.com(3L, EM_MANUTENCAO);
        when(manutencoes.findById(9L)).thenReturn(Optional.of(consertoDe(tv)));

        servico.fechar(9L, new FechamentoRequest(ResultadoManutencao.SEM_CONSERTO, null));

        assertThat(tv.getStatus()).isEqualTo(BAIXADO);
        assertThat(tv.getMotivoBaixa()).isEqualTo(MotivoBaixa.SEM_CONSERTO);
        assertThat(tv.getBaixadoEm()).isEqualTo(AGORA);
        verify(reservas).cancelarPendentes(tv, "o item recebeu baixa", AGORA);
    }

    @Test
    void fecharDuasVezesDaConflito() {
        Manutencao fechado = consertoDe(AtivoDeTeste.com(3L, DISPONIVEL));
        fechado.fechar(AGORA.minus(Duration.ofDays(1)), ResultadoManutencao.CONSERTADO, null);
        when(manutencoes.findById(9L)).thenReturn(Optional.of(fechado));

        assertThatThrownBy(() -> servico.fechar(9L, new FechamentoRequest(ResultadoManutencao.CONSERTADO, null)))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("O conserto 9 já foi fechado.");
    }
}
