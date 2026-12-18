package io.github.ryanbragajr.patrimo.hoje;

import io.github.ryanbragajr.patrimo.ativo.Ativo;
import io.github.ryanbragajr.patrimo.emprestimo.Emprestimo;
import io.github.ryanbragajr.patrimo.pessoa.PessoaResponse;
import io.github.ryanbragajr.patrimo.reserva.Reserva;
import io.github.ryanbragajr.patrimo.reserva.StatusReserva;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Uma linha do painel do dia: um item que sai ou volta. Os horários vêm crus; a situação ("agora", "atrasado"...) é
 * calculada na tela, que assim acompanha o relógio sem buscar de novo.
 *
 * @param id       a chave da linha na tela ("E12-D": devolução do empréstimo 12), que também guarda o "Visto"
 * @param previsto o horário marcado; vazio na devolução de empréstimo, que só tem dia
 * @param prazo    o dia da devolução do empréstimo; vazio nas reservas, que têm horário
 * @param feitoEm  quando a saída ou a volta foi registrada; vazio enquanto não aconteceu
 */
public record MovimentoDoDia(
        String id,
        Origem origem,
        Long origemId,
        Tipo tipo,
        Instant previsto,
        LocalDate prazo,
        Instant feitoEm,
        Item item,
        PessoaResponse pessoa) {

    public enum Origem { EMPRESTIMO, RESERVA }

    public enum Tipo { SAIDA, DEVOLUCAO }

    /** O item com o que o painel mostra: a categoria embaixo do nome e a placa, quando há. */
    public record Item(Long id, String codigo, String nome, String categoria, String placa) {

        static Item de(Ativo ativo) {
            return new Item(ativo.getId(), ativo.getCodigo(), ativo.getNome(), ativo.getCategoria().getNome(),
                    ativo.getPlaca());
        }
    }

    static MovimentoDoDia saida(Emprestimo emprestimo) {
        return new MovimentoDoDia("E" + emprestimo.getId() + "-S", Origem.EMPRESTIMO, emprestimo.getId(), Tipo.SAIDA,
                emprestimo.getRetiradoEm(), null, emprestimo.getRetiradoEm(), Item.de(emprestimo.getAtivo()),
                PessoaResponse.de(emprestimo.getPessoa()));
    }

    static MovimentoDoDia devolucao(Emprestimo emprestimo) {
        return new MovimentoDoDia("E" + emprestimo.getId() + "-D", Origem.EMPRESTIMO, emprestimo.getId(),
                Tipo.DEVOLUCAO, null, emprestimo.getDevolucaoPrevista(), emprestimo.getDevolvidoEm(),
                Item.de(emprestimo.getAtivo()), PessoaResponse.de(emprestimo.getPessoa()));
    }

    static MovimentoDoDia saida(Reserva reserva) {
        return new MovimentoDoDia("R" + reserva.getId() + "-S", Origem.RESERVA, reserva.getId(), Tipo.SAIDA,
                reserva.getInicio(), null, reserva.getRetiradaEm(), Item.de(reserva.getAtivo()),
                PessoaResponse.de(reserva.getPessoa()));
    }

    static MovimentoDoDia devolucao(Reserva reserva) {
        Instant voltou = reserva.getStatus() == StatusReserva.CONCLUIDA ? reserva.getEncerradaEm() : null;
        return new MovimentoDoDia("R" + reserva.getId() + "-D", Origem.RESERVA, reserva.getId(), Tipo.DEVOLUCAO,
                reserva.getFim(), null, voltou, Item.de(reserva.getAtivo()), PessoaResponse.de(reserva.getPessoa()));
    }
}
