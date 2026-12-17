package io.github.ryanbragajr.patrimo.baixa;

import static io.github.ryanbragajr.patrimo.ativo.StatusAtivo.BAIXADO;
import static io.github.ryanbragajr.patrimo.ativo.StatusAtivo.EM_MANUTENCAO;
import static io.github.ryanbragajr.patrimo.ativo.StatusAtivo.EM_USO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.ryanbragajr.patrimo.ativo.Ativo;
import io.github.ryanbragajr.patrimo.ativo.AtivoDeTeste;
import io.github.ryanbragajr.patrimo.ativo.AtivoRepository;
import io.github.ryanbragajr.patrimo.ativo.AtivoResponse;
import io.github.ryanbragajr.patrimo.ativo.MotivoBaixa;
import io.github.ryanbragajr.patrimo.emprestimo.Emprestimo;
import io.github.ryanbragajr.patrimo.emprestimo.EmprestimoRepository;
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import io.github.ryanbragajr.patrimo.pessoa.Pessoa;
import io.github.ryanbragajr.patrimo.reserva.ReservaService;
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
class BaixaServiceTest {

    private static final Instant AGORA = Instant.parse("2026-03-10T13:00:00Z");

    @Mock
    AtivoRepository ativos;

    @Mock
    EmprestimoRepository emprestimos;

    @Mock
    ReservaService reservas;

    BaixaService servico;

    @BeforeEach
    void montar() {
        servico = new BaixaService(ativos, emprestimos, reservas, Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    @Test
    void roubadoComAPessoaRecebeBaixaEOEmprestimoFecha() { // escolha 2 do Ryan
        Ativo celular = AtivoDeTeste.com(2L, EM_USO);
        Emprestimo aberto = new Emprestimo(celular, new Pessoa(), AGORA.minus(Duration.ofDays(30)), null, null);
        when(ativos.findById(2L)).thenReturn(Optional.of(celular));
        when(emprestimos.findByAtivoIdAndDevolvidoEmIsNull(2L)).thenReturn(Optional.of(aberto));

        AtivoResponse baixado = servico.darBaixa(2L, new BaixaRequest(MotivoBaixa.ROUBO, " B.O. 123/2026 "));

        assertThat(baixado.status()).isEqualTo(BAIXADO);
        assertThat(baixado.baixa()).isEqualTo(new AtivoResponse.Baixa(AGORA, MotivoBaixa.ROUBO, "B.O. 123/2026"));
        assertThat(aberto.getDevolvidoEm()).isEqualTo(AGORA);
        assertThat(aberto.getObservacaoDevolucao()).isEqualTo("não voltou (baixa por roubo)");
        verify(reservas).encerrarRetirada(celular, "não voltou (baixa por roubo)", AGORA);
        verify(reservas).cancelarPendentes(celular, "o item recebeu baixa", AGORA);
    }

    @Test
    void aBaixaEhDefinitiva() { // escolha 3 do Ryan
        when(ativos.findById(2L)).thenReturn(Optional.of(AtivoDeTeste.com(2L, BAIXADO)));

        assertThatThrownBy(() -> servico.darBaixa(2L, new BaixaRequest(MotivoBaixa.VENDA, null)))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Não dá para dar baixa: o PAT-000002 está baixado.");
    }

    @Test
    void itemNoConsertoPedeOFechamentoDoConserto() {
        when(ativos.findById(2L)).thenReturn(Optional.of(AtivoDeTeste.com(2L, EM_MANUTENCAO)));

        assertThatThrownBy(() -> servico.darBaixa(2L, new BaixaRequest(MotivoBaixa.DESCARTE, null)))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("feche o conserto com o resultado SEM_CONSERTO");
    }

    @Test
    void semConsertoSoPeloFechamentoDoConserto() {
        assertThatThrownBy(() -> servico.darBaixa(2L, new BaixaRequest(MotivoBaixa.SEM_CONSERTO, null)))
                .isInstanceOf(RegraVioladaException.class);
        verifyNoInteractions(ativos, emprestimos, reservas);
    }
}
