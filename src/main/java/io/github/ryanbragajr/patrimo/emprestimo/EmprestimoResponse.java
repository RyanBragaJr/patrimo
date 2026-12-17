package io.github.ryanbragajr.patrimo.emprestimo;

import io.github.ryanbragajr.patrimo.ativo.AtivoResumo;
import io.github.ryanbragajr.patrimo.pessoa.PessoaResponse;
import java.time.Instant;
import java.time.LocalDate;

public record EmprestimoResponse(
        Long id,
        AtivoResumo ativo,
        PessoaResponse pessoa,
        Instant retiradoEm,
        LocalDate devolucaoPrevista,
        Instant devolvidoEm,
        String observacao,
        String observacaoDevolucao,
        boolean atrasado) {

    static EmprestimoResponse de(Emprestimo emprestimo, LocalDate hoje) {
        return new EmprestimoResponse(
                emprestimo.getId(),
                AtivoResumo.de(emprestimo.getAtivo()),
                PessoaResponse.de(emprestimo.getPessoa()),
                emprestimo.getRetiradoEm(),
                emprestimo.getDevolucaoPrevista(),
                emprestimo.getDevolvidoEm(),
                emprestimo.getObservacao(),
                emprestimo.getObservacaoDevolucao(),
                emprestimo.atrasado(hoje));
    }
}
