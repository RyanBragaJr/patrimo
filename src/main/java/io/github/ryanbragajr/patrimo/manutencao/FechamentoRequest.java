package io.github.ryanbragajr.patrimo.manutencao;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

/** O custo é opcional (garantia, ou o orçamento ainda não chegou). */
public record FechamentoRequest(
        @NotNull ResultadoManutencao resultado,
        @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal custo) {
}
