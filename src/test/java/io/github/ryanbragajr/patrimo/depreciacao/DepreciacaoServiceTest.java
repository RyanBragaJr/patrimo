package io.github.ryanbragajr.patrimo.depreciacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import io.github.ryanbragajr.patrimo.ativo.Ativo;
import io.github.ryanbragajr.patrimo.ativo.AtivoDeTeste;
import io.github.ryanbragajr.patrimo.ativo.AtivoRepository;
import io.github.ryanbragajr.patrimo.ativo.MotivoBaixa;
import io.github.ryanbragajr.patrimo.ativo.StatusAtivo;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DepreciacaoServiceTest {

    // 17/12/2026, 09:00 em São Paulo
    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-17T12:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    @Mock
    AtivoRepository ativos;

    DepreciacaoService servico;

    @BeforeEach
    void montar() {
        servico = new DepreciacaoService(ativos, RELOGIO);
    }

    /** Um item da categoria Notebook (60 meses, residual 0%), como a V4 deixa no banco. */
    private static Ativo item(long id, String nome, String compra, String custo) {
        Ativo ativo = AtivoDeTeste.com(id, StatusAtivo.DISPONIVEL);
        ativo.setNome(nome);
        ativo.setDataAquisicao(LocalDate.parse(compra));
        ativo.setValorAquisicao(new BigDecimal(custo));
        return ativo;
    }

    private static DepreciacaoResponse resposta(String em, int meses, String acumulada, String contabil) {
        return new DepreciacaoResponse(LocalDate.parse(em), new BigDecimal("6000.00"), 60, new BigDecimal("0.00"),
                meses, new BigDecimal(acumulada), new BigDecimal(contabil));
    }

    @Test
    void semDataAContaEhDeHojeEmSaoPaulo() {
        when(ativos.findById(1L)).thenReturn(Optional.of(item(1, "Notebook", "2026-03-15", "6000.00")));

        assertThat(servico.doAtivo(1L, null)).isEqualTo(resposta("2026-12-17", 10, "1000.00", "5000.00"));
    }

    @Test
    void aBaixaCongelaAContaNoDiaDaBaixaEmSaoPaulo() {
        Ativo vendido = item(2, "Notebook vendido", "2026-03-15", "6000.00");
        // 01:00 de 01/06 em UTC ainda é 31/05 em São Paulo: a conta para em maio (mar, abr, mai = 3 meses)
        vendido.darBaixa(MotivoBaixa.VENDA, null, Instant.parse("2026-06-01T01:00:00Z"));
        when(ativos.findById(2L)).thenReturn(Optional.of(vendido));

        assertThat(servico.doAtivo(2L, LocalDate.of(2030, 1, 1))).isEqualTo(resposta("2026-05-31", 3, "300.00", "5700.00"));
        // Antes da baixa, a conta segue normal
        assertThat(servico.doAtivo(2L, LocalDate.of(2026, 4, 30))).isEqualTo(resposta("2026-04-30", 2, "200.00", "5800.00"));
    }

    @Test
    void itemQueNaoExisteDa404() {
        when(ativos.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.doAtivo(9L, null))
                .isInstanceOf(NaoEncontradoException.class)
                .hasMessage("Ativo 9 não encontrado.");
    }

    @Test
    void csvParaOExcelBrasileiro() {
        Ativo mesa = item(5, "Mesa; com \"aspas\"", "2026-06-10", "1500.00");
        Ativo golpe = item(6, "=HYPERLINK(\"http://x\")", "2026-01-05", "300.00");
        // Fim de 31/12 em São Paulo = 03:00 de 01/01 em UTC: quem foi baixado antes disso já saiu do patrimônio
        when(ativos.noPatrimonio(LocalDate.of(2026, 12, 31), Instant.parse("2027-01-01T03:00:00Z")))
                .thenReturn(List.of(mesa, golpe));

        DepreciacaoService.Relatorio relatorio = servico.patrimonioCsv(LocalDate.of(2026, 12, 31));

        assertThat(relatorio.em()).isEqualTo(LocalDate.of(2026, 12, 31));
        assertThat(relatorio.csv()).isEqualTo("\uFEFF"
                + "Código;Nome;Categoria;Aquisição;Custo;Vida útil (meses);Meses depreciados;"
                + "Depreciação acumulada;Valor contábil\r\n"
                + "PAT-000005;\"Mesa; com \"\"aspas\"\"\";Notebook;10/06/2026;1500,00;60;7;175,00;1325,00\r\n"
                + "PAT-000006;\"'=HYPERLINK(\"\"http://x\"\")\";Notebook;05/01/2026;300,00;60;12;60,00;240,00\r\n");
    }

    @Test
    void csvSemDataEhOPatrimonioDeHoje() {
        when(ativos.noPatrimonio(LocalDate.of(2026, 12, 17), Instant.parse("2026-12-18T03:00:00Z"))).thenReturn(List.of());

        assertThat(servico.patrimonioCsv(null).em()).isEqualTo(LocalDate.of(2026, 12, 17));
    }

    @Test
    void campoDeTextoNaoViraFormulaNemQuebraAsColunas() {
        assertThat(DepreciacaoService.campo(null)).isEmpty();
        assertThat(DepreciacaoService.campo("")).isEmpty();
        assertThat(DepreciacaoService.campo("Notebook Dell")).isEqualTo("Notebook Dell");
        assertThat(DepreciacaoService.campo("-5 graus")).isEqualTo("'-5 graus");
        assertThat(DepreciacaoService.campo("+55 11 99999")).isEqualTo("'+55 11 99999");
        assertThat(DepreciacaoService.campo("@SOMA(A1)")).isEqualTo("'@SOMA(A1)");
        assertThat(DepreciacaoService.campo("duas\nlinhas")).isEqualTo("\"duas\nlinhas\"");
    }
}
