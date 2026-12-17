package io.github.ryanbragajr.patrimo.reserva;

import io.github.ryanbragajr.patrimo.ativo.AtivoResumo;
import io.github.ryanbragajr.patrimo.pessoa.PessoaResponse;
import java.time.Instant;

public record ReservaResponse(
        Long id,
        AtivoResumo ativo,
        PessoaResponse pessoa,
        Instant inicio,
        Instant fim,
        StatusReserva status,
        String observacao,
        Instant retiradaEm,
        Instant encerradaEm,
        String observacaoEncerramento,
        boolean atrasada) {

    static ReservaResponse de(Reserva reserva, Instant agora) {
        return new ReservaResponse(
                reserva.getId(),
                AtivoResumo.de(reserva.getAtivo()),
                PessoaResponse.de(reserva.getPessoa()),
                reserva.getInicio(),
                reserva.getFim(),
                reserva.getStatus(),
                reserva.getObservacao(),
                reserva.getRetiradaEm(),
                reserva.getEncerradaEm(),
                reserva.getObservacaoEncerramento(),
                reserva.atrasada(agora));
    }
}
