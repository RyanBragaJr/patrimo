package io.github.ryanbragajr.patrimo.hoje;

import io.github.ryanbragajr.patrimo.ativo.AtivoRepository;
import io.github.ryanbragajr.patrimo.ativo.StatusAtivo;
import io.github.ryanbragajr.patrimo.emprestimo.Emprestimo;
import io.github.ryanbragajr.patrimo.emprestimo.EmprestimoRepository;
import io.github.ryanbragajr.patrimo.reserva.Reserva;
import io.github.ryanbragajr.patrimo.reserva.ReservaRepository;
import io.github.ryanbragajr.patrimo.reserva.StatusReserva;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class HojeService {

    private final EmprestimoRepository emprestimos;
    private final ReservaRepository reservas;
    private final AtivoRepository ativos;
    private final Clock relogio;

    HojeService(EmprestimoRepository emprestimos, ReservaRepository reservas, AtivoRepository ativos, Clock relogio) {
        this.emprestimos = emprestimos;
        this.reservas = reservas;
        this.ativos = ativos;
        this.relogio = relogio;
    }

    HojeResponse hoje() {
        ZoneId fuso = relogio.getZone();
        LocalDate dia = LocalDate.now(relogio);
        Instant inicio = dia.atStartOfDay(fuso).toInstant();
        Instant fim = dia.plusDays(1).atStartOfDay(fuso).toInstant();

        List<MovimentoDoDia> movimentos = new ArrayList<>();
        for (Emprestimo emprestimo : emprestimos.doDia(dia, inicio, fim)) {
            if (dentro(emprestimo.getRetiradoEm(), inicio, fim)) {
                movimentos.add(MovimentoDoDia.saida(emprestimo));
            }
            // O prazo pode ser vazio: o item fica com a pessoa sem data para voltar, e não vence nunca
            LocalDate prazo = emprestimo.getDevolucaoPrevista();
            boolean vence = emprestimo.getDevolvidoEm() == null && prazo != null && !prazo.isAfter(dia);
            if (vence || dentro(emprestimo.getDevolvidoEm(), inicio, fim)) {
                movimentos.add(MovimentoDoDia.devolucao(emprestimo));
            }
        }
        for (Reserva reserva : reservas.doDia(inicio, fim)) {
            if (dentro(reserva.getInicio(), inicio, fim)) {
                movimentos.add(MovimentoDoDia.saida(reserva));
            }
            // Só volta o que saiu: uma reserva que ninguém retirou não tem devolução
            boolean atrasada = reserva.getStatus() == StatusReserva.ATIVA && reserva.getFim().isBefore(inicio);
            if (reserva.getRetiradaEm() != null && (dentro(reserva.getFim(), inicio, fim) || atrasada)) {
                movimentos.add(MovimentoDoDia.devolucao(reserva));
            }
        }
        movimentos.sort(Comparator.comparing((MovimentoDoDia m) -> ordem(m, fuso)).thenComparing(m -> m.item().codigo()));
        return new HojeResponse(dia, movimentos, ativos.countByStatus(StatusAtivo.EM_MANUTENCAO));
    }

    // Pela hora marcada. A devolução de empréstimo só tem dia: vai para o fim daquele dia, ou, sem prazo nenhum
    // (voltou hoje um item que não tinha data), para a hora em que voltou.
    private static Instant ordem(MovimentoDoDia movimento, ZoneId fuso) {
        if (movimento.previsto() != null) {
            return movimento.previsto();
        }
        return movimento.prazo() != null ? movimento.prazo().plusDays(1).atStartOfDay(fuso).toInstant() : movimento.feitoEm();
    }

    private static boolean dentro(Instant momento, Instant inicio, Instant fim) {
        return momento != null && !momento.isBefore(inicio) && momento.isBefore(fim);
    }
}
