package io.github.ryanbragajr.patrimo.depreciacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Escrito antes da função (TDD). Os valores já seguem as escolhas do Ryan:
 * o mês da compra conta (escolha 1) e o empate no meio do centavo vai para o par (escolha 2).
 */
class DepreciacaoTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
            # caso                                    | custo    | resid. % | vida | compra     | em         | meses | residual | acumulada | contábil
            notebook: na véspera da compra            | 6000.00  | 0        | 60   | 2026-03-15 | 2026-03-14 | 0     | 0.00     | 0.00      | 6000.00
            notebook: no dia da compra (escolha 1)    | 6000.00  | 0        | 60   | 2026-03-15 | 2026-03-15 | 1     | 0.00     | 100.00    | 5900.00
            notebook: fim do mês da compra            | 6000.00  | 0        | 60   | 2026-03-15 | 2026-03-31 | 1     | 0.00     | 100.00    | 5900.00
            notebook: 31/12                           | 6000.00  | 0        | 60   | 2026-03-15 | 2026-12-31 | 10    | 0.00     | 1000.00   | 5000.00
            notebook: penúltimo mês                   | 6000.00  | 0        | 60   | 2026-03-15 | 2031-01-31 | 59    | 0.00     | 5900.00   | 100.00
            notebook: último mês (fev/2031)           | 6000.00  | 0        | 60   | 2026-03-15 | 2031-02-28 | 60    | 0.00     | 6000.00   | 0.00
            notebook: anos depois da vida útil        | 6000.00  | 0        | 60   | 2026-03-15 | 2040-06-30 | 60    | 0.00     | 6000.00   | 0.00
            móveis: 119 de 120 meses (991,666…)       | 1000.00  | 0        | 120  | 2026-01-10 | 2035-11-30 | 119   | 0.00     | 991.67    | 8.33
            móveis: o último mês fecha no centavo     | 1000.00  | 0        | 120  | 2026-01-10 | 2035-12-31 | 120   | 0.00     | 1000.00   | 0.00
            carro com 10% de residual: 1º mês         | 72000.00 | 10       | 60   | 2026-12-01 | 2026-12-17 | 1     | 7200.00  | 1080.00   | 70920.00
            carro: nunca fica abaixo do residual      | 72000.00 | 10       | 60   | 2026-12-01 | 2040-01-01 | 60    | 7200.00  | 64800.00  | 7200.00
            moto: 250,005 fica no par (escolha 2)     | 12000.24 | 0        | 48   | 2026-12-01 | 2026-12-31 | 1     | 0.00     | 250.00    | 11750.24
            moto: 250,015 sobe para o par (escolha 2) | 12000.72 | 0        | 48   | 2026-12-01 | 2026-12-31 | 1     | 0.00     | 250.02    | 11750.70
            residual de 100%: não deprecia            | 5000.00  | 100      | 60   | 2026-01-01 | 2026-12-31 | 12    | 5000.00  | 0.00      | 5000.00
            custo zero                                | 0.00     | 0        | 60   | 2026-01-01 | 2026-12-31 | 12    | 0.00     | 0.00      | 0.00
            """)
    void calcula(String caso, BigDecimal custo, BigDecimal residualPct, int vidaUtilMeses, LocalDate compra,
            LocalDate em, int meses, BigDecimal residual, BigDecimal acumulada, BigDecimal contabil) {
        Depreciacao.Posicao posicao = Depreciacao.calcular(custo, residualPct, vidaUtilMeses, compra, em);

        // isEqualTo também compara a escala: dinheiro sai sempre com 2 casas (1000.00, não 1000 nem 1000.000)
        assertThat(posicao.meses()).isEqualTo(meses);
        assertThat(posicao.valorResidual()).isEqualTo(residual);
        assertThat(posicao.acumulada()).isEqualTo(acumulada);
        assertThat(posicao.valorContabil()).isEqualTo(contabil);
    }
}
