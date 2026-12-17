package io.github.ryanbragajr.patrimo.categoria;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** Os mesmos limites dos CHECKs da V4: até 50 anos de vida útil e residual de 0% a 100%. */
public record DepreciacaoDaCategoriaRequest(
        @NotNull @Min(1) @Max(600) Integer vidaUtilMeses,
        @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal valorResidualPct) {
}
