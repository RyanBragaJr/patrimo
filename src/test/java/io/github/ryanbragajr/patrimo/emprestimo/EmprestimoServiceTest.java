package io.github.ryanbragajr.patrimo.emprestimo;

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
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import io.github.ryanbragajr.patrimo.pessoa.Pessoa;
import io.github.ryanbragajr.patrimo.pessoa.PessoaRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmprestimoServiceTest {

    // Já é 11/03 no relógio do servidor (UTC), mas ainda 10/03 às 23h em São Paulo
    private static final Instant AGORA = Instant.parse("2026-03-11T02:00:00Z");

    @Mock
    EmprestimoRepository emprestimos;

    @Mock
    AtivoRepository ativos;

    @Mock
    PessoaRepository pessoas;

    EmprestimoService servico;

    private final Pessoa ana = new Pessoa();

    @BeforeEach
    void montar() {
        ana.setNome("Ana Souza");
        servico = new EmprestimoService(emprestimos, ativos, pessoas,
                Clock.fixed(AGORA, ZoneId.of("America/Sao_Paulo")));
    }

    private Emprestimo emprestimoDe(Ativo ativo, LocalDate devolucaoPrevista) {
        return new Emprestimo(ativo, ana, AGORA.minus(Duration.ofDays(5)), devolucaoPrevista, null);
    }

    @Test
    void itemReservavelNaoSaiPorEmprestimo() {
        Ativo carro = AtivoDeTeste.com(7L, DISPONIVEL);
        carro.setReservavel(true);
        when(ativos.findById(7L)).thenReturn(Optional.of(carro));

        assertThatThrownBy(() -> servico.emprestar(new EmprestimoRequest(7L, 5L, null, null)))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessage("O PAT-000007 é de uso compartilhado: ele sai por reserva, não por empréstimo.");
        assertThat(carro.getStatus()).isEqualTo(DISPONIVEL);
    }

    @Test
    void emprestarDeixaOItemEmUso() {
        Ativo notebook = AtivoDeTeste.com(1L, DISPONIVEL);
        when(ativos.findById(1L)).thenReturn(Optional.of(notebook));
        when(pessoas.findById(5L)).thenReturn(Optional.of(ana));
        when(emprestimos.save(any())).thenAnswer(chamada -> chamada.getArgument(0));

        EmprestimoResponse criado = servico.emprestar(
                new EmprestimoRequest(1L, 5L, LocalDate.of(2026, 3, 20), "  para a viagem  "));

        assertThat(notebook.getStatus()).isEqualTo(EM_USO);
        assertThat(criado.retiradoEm()).isEqualTo(AGORA);
        assertThat(criado.pessoa().nome()).isEqualTo("Ana Souza");
        assertThat(criado.observacao()).isEqualTo("para a viagem");
        assertThat(criado.atrasado()).isFalse();
    }

    @Test
    void naoEmprestaItemQueEstaNoConserto() {
        when(ativos.findById(1L)).thenReturn(Optional.of(AtivoDeTeste.com(1L, EM_MANUTENCAO)));
        when(pessoas.findById(5L)).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> servico.emprestar(new EmprestimoRequest(1L, 5L, null, null)))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Não dá para emprestar: o PAT-000001 está em manutenção.");
        verify(emprestimos, never()).save(any());
    }

    @Test
    void pessoaQueNaoExisteDa422() {
        when(ativos.findById(1L)).thenReturn(Optional.of(AtivoDeTeste.com(1L, DISPONIVEL)));
        when(pessoas.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.emprestar(new EmprestimoRequest(1L, 99L, null, null)))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessage("A pessoa 99 não existe.");
    }

    @Test
    void devolverEncerraEDeixaDisponivel() {
        Ativo notebook = AtivoDeTeste.com(1L, EM_USO);
        when(emprestimos.findById(7L)).thenReturn(Optional.of(emprestimoDe(notebook, null)));

        EmprestimoResponse devolvido = servico.devolver(7L, " voltou com um risco na tampa ");

        assertThat(notebook.getStatus()).isEqualTo(DISPONIVEL);
        assertThat(devolvido.devolvidoEm()).isEqualTo(AGORA);
        assertThat(devolvido.observacaoDevolucao()).isEqualTo("voltou com um risco na tampa");
    }

    @Test
    void devolverDuasVezesDaConflito() {
        Emprestimo encerrado = emprestimoDe(AtivoDeTeste.com(1L, DISPONIVEL), null);
        encerrado.encerrar(AGORA.minus(Duration.ofDays(1)), null);
        when(emprestimos.findById(7L)).thenReturn(Optional.of(encerrado));

        assertThatThrownBy(() -> servico.devolver(7L, null))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("O empréstimo 7 já foi encerrado.");
    }

    @Test
    void atrasadoContaODiaDeSaoPauloENaoODoServidor() {
        when(emprestimos.findById(1L)).thenReturn(Optional.of(emprestimoDe(AtivoDeTeste.com(1L, EM_USO), LocalDate.of(2026, 3, 10))));
        when(emprestimos.findById(2L)).thenReturn(Optional.of(emprestimoDe(AtivoDeTeste.com(2L, EM_USO), LocalDate.of(2026, 3, 9))));

        assertThat(servico.buscar(1L).atrasado()).as("vence hoje (10/03 em São Paulo): ainda não atrasou").isFalse();
        assertThat(servico.buscar(2L).atrasado()).as("venceu ontem").isTrue();
    }
}
