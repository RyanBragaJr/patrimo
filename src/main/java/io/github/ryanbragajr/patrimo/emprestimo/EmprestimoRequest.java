package io.github.ryanbragajr.patrimo.emprestimo;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record EmprestimoRequest(
        @NotNull Long ativoId,
        @NotNull Long pessoaId,
        // Opcional: o notebook de quem trabalha com ele fica sem data para voltar
        @FutureOrPresent LocalDate devolucaoPrevista,
        @Size(max = 500) String observacao) {
}
