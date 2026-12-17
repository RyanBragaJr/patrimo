package io.github.ryanbragajr.patrimo.baixa;

import io.github.ryanbragajr.patrimo.ativo.MotivoBaixa;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BaixaRequest(@NotNull MotivoBaixa motivo, @Size(max = 500) String observacao) {
}
