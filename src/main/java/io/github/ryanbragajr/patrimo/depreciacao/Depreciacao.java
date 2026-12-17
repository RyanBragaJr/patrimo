package io.github.ryanbragajr.patrimo.depreciacao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

/**
 * A depreciação linear e mensal de um bem: quanto do custo já foi consumido numa data.
 * As duas regras de contagem são escolhas do Ryan (17/12/2026).
 */
final class Depreciacao {

    // Escolha 1 do Ryan: o item deprecia desde o mês em que entra em uso, como diz a Receita ("posto em serviço")
    static final boolean CONTA_O_MES_DA_COMPRA = true;

    // Escolha 2 do Ryan: a regra do par da ABNT (NBR 5891); num relatório com muitos itens, os empates não inflam o total
    static final RoundingMode ARREDONDAMENTO = RoundingMode.HALF_EVEN;

    /** Onde o bem está numa data. Os valores em reais saem sempre com 2 casas. */
    record Posicao(int meses, BigDecimal valorResidual, BigDecimal acumulada, BigDecimal valorContabil) {
    }

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private Depreciacao() {
    }

    static Posicao calcular(BigDecimal custo, BigDecimal residualPct, int vidaUtilMeses, LocalDate aquisicao,
            LocalDate em) {
        BigDecimal residual = custo.multiply(residualPct).divide(CEM, 2, ARREDONDAMENTO);
        BigDecimal depreciavel = custo.subtract(residual);

        // Meses do calendário, não de 30 dias: de 15/03 a 31/12 são mar, abr… dez. A posição numa data inclui o mês dela.
        long decorridos = em.isBefore(aquisicao) ? 0
                : ChronoUnit.MONTHS.between(YearMonth.from(aquisicao), YearMonth.from(em))
                        + (CONTA_O_MES_DA_COMPRA ? 1 : 0);
        int meses = Math.clamp(decorridos, 0, vidaUtilMeses);

        // Multiplica antes de dividir: arredonda uma vez só, e o último mês fecha no centavo.
        // Somando a parcela de cada mês já arredondada, R$ 1.000,00 em 120 meses daria 8,33 × 120 = R$ 999,60.
        BigDecimal acumulada = depreciavel.multiply(BigDecimal.valueOf(meses))
                .divide(BigDecimal.valueOf(vidaUtilMeses), 2, ARREDONDAMENTO);
        return new Posicao(meses, residual, acumulada, custo.subtract(acumulada));
    }
}
