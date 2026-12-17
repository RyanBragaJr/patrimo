package io.github.ryanbragajr.patrimo.depreciacao;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Quanto o item vale no papel numa data. Para um item baixado, a data é a da baixa. */
public record DepreciacaoResponse(
        LocalDate em,
        BigDecimal custo,
        int vidaUtilMeses,
        BigDecimal valorResidual,
        int mesesDepreciados,
        BigDecimal acumulada,
        BigDecimal valorContabil) {
}
