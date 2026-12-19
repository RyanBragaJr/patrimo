package io.github.ryanbragajr.patrimo.reserva;

import io.github.ryanbragajr.patrimo.ativo.AtivoResumo;
import io.github.ryanbragajr.patrimo.pessoa.PessoaResponse;
import io.github.ryanbragajr.patrimo.usuario.Conta;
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

    /**
     * A reserva como um colega a vê: quem reservou e quando. O e-mail, o setor e as observações ficam para o dono e para o
     * gestor; sem isto, a agenda de cada item entregaria ao colaborador a lista de pessoas, que é só do gestor.
     */
    ReservaResponse vistaPor(Conta quem) {
        if (quem.gestor() || pessoa.id().equals(quem.pessoaId())) {
            return this;
        }
        return new ReservaResponse(id, ativo, new PessoaResponse(pessoa.id(), pessoa.nome(), null, null), inicio, fim,
                status, null, retiradaEm, encerradaEm, null, atrasada);
    }
}
