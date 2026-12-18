package io.github.ryanbragajr.patrimo.reserva;

import static io.github.ryanbragajr.patrimo.ativo.StatusAtivo.BAIXADO;
import static io.github.ryanbragajr.patrimo.ativo.StatusAtivo.DISPONIVEL;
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
import io.github.ryanbragajr.patrimo.erro.ProibidoException;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import io.github.ryanbragajr.patrimo.pessoa.Pessoa;
import io.github.ryanbragajr.patrimo.pessoa.PessoaRepository;
import io.github.ryanbragajr.patrimo.usuario.Conta;
import io.github.ryanbragajr.patrimo.usuario.Papel;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    // 17/12 às 09:00 em São Paulo
    private static final Instant AGORA = Instant.parse("2026-12-17T12:00:00Z");
    private static final OffsetDateTime AMANHA_9H = OffsetDateTime.parse("2026-12-18T09:00-03:00");
    private static final OffsetDateTime AMANHA_12H = OffsetDateTime.parse("2026-12-18T12:00-03:00");

    // Quem pede: a Ana (pessoa 5) é a dona das reservas destes testes
    private static final Conta GESTOR = new Conta(1L, "gestor@empresa.com", "x", Papel.GESTOR);
    private static final Conta ANA = new Conta(5L, "ana@empresa.com", "x", Papel.COLABORADOR);
    private static final Conta BRUNO = new Conta(6L, "bruno@empresa.com", "x", Papel.COLABORADOR);

    @Mock
    ReservaRepository reservas;

    @Mock
    AtivoRepository ativos;

    @Mock
    PessoaRepository pessoas;

    ReservaService servico;

    private final Pessoa ana = new Pessoa();
    private Ativo carro;

    @BeforeEach
    void montar() {
        ana.setNome("Ana Souza");
        ReflectionTestUtils.setField(ana, "id", 5L);
        carro = AtivoDeTeste.com(7L, DISPONIVEL);
        carro.setReservavel(true);
        servico = new ReservaService(reservas, ativos, pessoas, Clock.fixed(AGORA, ZoneId.of("America/Sao_Paulo")));
    }

    private Reserva reservaDoCarro(long id, Instant inicio, Instant fim) {
        Reserva reserva = new Reserva(carro, ana, inicio, fim, PoliticaDeReserva.FOLGA, null);
        ReflectionTestUtils.setField(reserva, "id", id);
        return reserva;
    }

    private static ReservaRequest pedido(long ativoId) {
        return new ReservaRequest(ativoId, 5L, AMANHA_9H, AMANHA_12H, "  viagem a Campinas  ");
    }

    @Test
    void reservarGravaOFimMaisAFolga() { // escolha 3 do Ryan: 30 min
        when(ativos.findById(7L)).thenReturn(Optional.of(carro));
        when(pessoas.findById(5L)).thenReturn(Optional.of(ana));
        when(reservas.save(any())).thenAnswer(chamada -> chamada.getArgument(0));

        ReservaResponse criada = servico.reservar(pedido(7L), GESTOR);

        Instant meioDia = AMANHA_12H.toInstant();
        verify(reservas).conflitantes(7L, AMANHA_9H.toInstant(), meioDia.plus(Duration.ofMinutes(30)));
        ArgumentCaptor<Reserva> gravada = ArgumentCaptor.forClass(Reserva.class);
        verify(reservas).save(gravada.capture());
        assertThat(ReflectionTestUtils.getField(gravada.getValue(), "bloqueadoAte"))
                .isEqualTo(meioDia.plus(Duration.ofMinutes(30)));
        assertThat(criada.status()).isEqualTo(StatusReserva.ATIVA);
        assertThat(criada.observacao()).isEqualTo("viagem a Campinas");
        assertThat(carro.getStatus()).isEqualTo(DISPONIVEL); // reservar não tira o item de lá: só a retirada
    }

    @Test
    void itemQueNaoEhReservavelSaiPorEmprestimo() {
        Ativo notebook = AtivoDeTeste.com(1L, DISPONIVEL);
        when(ativos.findById(1L)).thenReturn(Optional.of(notebook));

        assertThatThrownBy(() -> servico.reservar(pedido(1L), GESTOR))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessage("O PAT-000001 não é reservável: ele sai por empréstimo.");
    }

    @Test
    void itemBaixadoNaoSeReserva() {
        Ativo baixado = AtivoDeTeste.com(8L, BAIXADO);
        baixado.setReservavel(true);
        when(ativos.findById(8L)).thenReturn(Optional.of(baixado));

        assertThatThrownBy(() -> servico.reservar(pedido(8L), GESTOR))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Não dá para reservar: o PAT-000008 está baixado.");
    }

    @Test
    void horarioOcupadoDevolveAReservaQueOcupa() {
        Reserva daBia = reservaDoCarro(15L, AMANHA_9H.minusHours(2).toInstant(), AMANHA_9H.toInstant().minusSeconds(900));
        when(ativos.findById(7L)).thenReturn(Optional.of(carro));
        when(pessoas.findById(5L)).thenReturn(Optional.of(ana));
        when(reservas.conflitantes(any(), any(), any())).thenReturn(List.of(daBia));

        // A da Bia termina 08:45, mas prende o carro até 09:15 por causa da folga
        assertThatThrownBy(() -> servico.reservar(pedido(7L), GESTOR))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("O PAT-000007 já está reservado de 18/12 às 07:00 a 18/12 às 08:45,"
                        + " e cada reserva prende o item por mais 30 min depois do fim.")
                .extracting(erro -> ((ReservaResponse) ((ConflitoException) erro).getConflito()).id())
                .isEqualTo(15L);
        verify(reservas, never()).save(any());
    }

    // O teste de corrida da integração achou os dois jeitos de perder no banco: a constraint (23P01) e o deadlock (40P01)
    @ParameterizedTest
    @ValueSource(strings = {"23P01", "40P01"})
    void corridaPerdidaNoBancoTambemViraConflito(String codigoDoPostgres) {
        when(ativos.findById(7L)).thenReturn(Optional.of(carro));
        when(pessoas.findById(5L)).thenReturn(Optional.of(ana));
        when(reservas.save(any())).thenThrow(codigoDoPostgres.equals("23P01")
                ? new DataIntegrityViolationException("reserva_sem_conflito")
                : new CannotAcquireLockException("deadlock detected"));

        assertThatThrownBy(() -> servico.reservar(pedido(7L), GESTOR))
                .isInstanceOf(ConflitoException.class)
                .hasMessageStartingWith("Esse horário do PAT-000007 acabou de ser reservado por outra pessoa.");
    }

    @Test
    void retirarAntesDoInicioDaConflito() {
        Reserva amanha = reservaDoCarro(20L, AMANHA_9H.toInstant(), AMANHA_12H.toInstant());
        when(reservas.findById(20L)).thenReturn(Optional.of(amanha));

        assertThatThrownBy(() -> servico.retirar(20L))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("A reserva 20 começa em 18/12 às 09:00: a retirada só pode ser feita a partir daí.");
        assertThat(carro.getStatus()).isEqualTo(DISPONIVEL);
    }

    @Test
    void retirarEDevolverMexemNoStatusDoItem() {
        Reserva agora = reservaDoCarro(21L, AGORA.minus(Duration.ofMinutes(10)), AGORA.plus(Duration.ofHours(2)));
        when(reservas.findById(21L)).thenReturn(Optional.of(agora));

        ReservaResponse retirada = servico.retirar(21L);
        assertThat(carro.getStatus()).isEqualTo(EM_USO);
        assertThat(retirada.retiradaEm()).isEqualTo(AGORA);

        ReservaResponse devolvida = servico.devolver(21L, " tanque cheio ");
        assertThat(carro.getStatus()).isEqualTo(DISPONIVEL);
        assertThat(devolvida.status()).isEqualTo(StatusReserva.CONCLUIDA);
        assertThat(devolvida.observacaoEncerramento()).isEqualTo("tanque cheio");
    }

    @Test
    void retirarDuasVezesOuDepoisDoFimDaConflito() {
        Reserva retirada = reservaDoCarro(24L, AGORA.minus(Duration.ofHours(1)), AGORA.plus(Duration.ofHours(1)));
        retirada.retirar(AGORA.minus(Duration.ofHours(1)));
        Reserva perdida = reservaDoCarro(25L, AGORA.minus(Duration.ofHours(3)), AGORA.minus(Duration.ofHours(1)));
        when(reservas.findById(24L)).thenReturn(Optional.of(retirada));
        when(reservas.findById(25L)).thenReturn(Optional.of(perdida));

        assertThatThrownBy(() -> servico.retirar(24L)).hasMessage("A reserva 24 já foi retirada.");
        assertThatThrownBy(() -> servico.retirar(25L))
                .hasMessage("A reserva 25 terminou sem retirada. Faça uma nova reserva.");
        assertThatThrownBy(() -> servico.devolver(25L, null))
                .hasMessage("A reserva 25 ainda não foi retirada. Para desistir dela, cancele.");
    }

    @Test
    void cancelarDuasVezesDaConflito() {
        Reserva cancelada = reservaDoCarro(26L, AMANHA_9H.toInstant(), AMANHA_12H.toInstant());
        cancelada.cancelar(AGORA, null);
        when(reservas.findById(26L)).thenReturn(Optional.of(cancelada));

        assertThatThrownBy(() -> servico.cancelar(26L, null, GESTOR))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("A reserva 26 já foi cancelada.");
    }

    @Test
    void cancelarDepoisDaRetiradaDaConflito() {
        Reserva retirada = reservaDoCarro(22L, AGORA.minus(Duration.ofHours(1)), AGORA.plus(Duration.ofHours(1)));
        retirada.retirar(AGORA.minus(Duration.ofHours(1)));
        when(reservas.findById(22L)).thenReturn(Optional.of(retirada));

        assertThatThrownBy(() -> servico.cancelar(22L, null, GESTOR))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("A reserva 22 já foi retirada: registre a devolução.");
    }

    @Test
    void oColaboradorReservaParaSi() {
        when(ativos.findById(7L)).thenReturn(Optional.of(carro));
        when(pessoas.findById(5L)).thenReturn(Optional.of(ana));
        when(reservas.save(any())).thenAnswer(chamada -> chamada.getArgument(0));

        assertThat(servico.reservar(pedido(7L), ANA).status()).isEqualTo(StatusReserva.ATIVA);
    }

    @Test
    void oColaboradorNaoReservaParaOutraPessoa() {
        assertThatThrownBy(() -> servico.reservar(pedido(7L), BRUNO))
                .isInstanceOf(ProibidoException.class)
                .hasMessage("Você só pode reservar para você.");
        verify(reservas, never()).save(any());
    }

    @Test
    void soQuemReservouOuUmGestorCancela() { // escolha 2 do Ryan: 403
        when(reservas.findById(27L)).thenReturn(Optional.of(reservaDoCarro(27L, AMANHA_9H.toInstant(), AMANHA_12H.toInstant())));
        when(reservas.findById(28L)).thenReturn(Optional.of(reservaDoCarro(28L, AMANHA_9H.toInstant(), AMANHA_12H.toInstant())));

        assertThatThrownBy(() -> servico.cancelar(27L, null, BRUNO))
                .isInstanceOf(ProibidoException.class)
                .hasMessage("Só quem fez a reserva ou um gestor pode cancelar.");
        assertThat(servico.buscar(27L).status()).isEqualTo(StatusReserva.ATIVA);
        assertThat(servico.cancelar(27L, null, ANA).status()).isEqualTo(StatusReserva.CANCELADA);
        assertThat(servico.cancelar(28L, null, GESTOR).status()).isEqualTo(StatusReserva.CANCELADA);
    }

    @Test
    void quemNaoEhDonoNaoDescobreSeAReservaJaFoiCancelada() {
        Reserva cancelada = reservaDoCarro(29L, AMANHA_9H.toInstant(), AMANHA_12H.toInstant());
        cancelada.cancelar(AGORA, null);
        when(reservas.findById(29L)).thenReturn(Optional.of(cancelada));

        assertThatThrownBy(() -> servico.cancelar(29L, null, BRUNO)).isInstanceOf(ProibidoException.class);
    }

    @Test
    void retiradaQueNaoVoltouNoFimFicaAtrasada() {
        Reserva ontem = reservaDoCarro(23L, AGORA.minus(Duration.ofDays(1)), AGORA.minus(Duration.ofHours(1)));
        ontem.retirar(AGORA.minus(Duration.ofDays(1)));
        when(reservas.findById(23L)).thenReturn(Optional.of(ontem));

        assertThat(servico.buscar(23L).atrasada()).isTrue();
    }
}
