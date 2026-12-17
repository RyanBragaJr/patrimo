package io.github.ryanbragajr.patrimo.depreciacao;

import io.github.ryanbragajr.patrimo.ativo.Ativo;
import io.github.ryanbragajr.patrimo.ativo.AtivoRepository;
import io.github.ryanbragajr.patrimo.categoria.Categoria;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepreciacaoService {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AtivoRepository ativos;
    private final Clock relogio;

    public DepreciacaoService(AtivoRepository ativos, Clock relogio) {
        this.ativos = ativos;
        this.relogio = relogio;
    }

    /** O CSV pronto e a data a que ele se refere (vai no nome do arquivo). */
    public record Relatorio(LocalDate em, String csv) {
    }

    @Transactional(readOnly = true)
    public DepreciacaoResponse doAtivo(Long id, LocalDate em) {
        Ativo ativo = ativos.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Ativo " + id + " não encontrado."));
        LocalDate data = em == null ? LocalDate.now(relogio) : em;
        if (ativo.getBaixadoEm() != null) {
            // O item baixado saiu do patrimônio: a conta para no dia da baixa
            LocalDate baixa = LocalDate.ofInstant(ativo.getBaixadoEm(), relogio.getZone());
            if (baixa.isBefore(data)) {
                data = baixa;
            }
        }
        Depreciacao.Posicao posicao = posicao(ativo, data);
        return new DepreciacaoResponse(data, ativo.getValorAquisicao(), ativo.getCategoria().getVidaUtilMeses(),
                posicao.valorResidual(), posicao.meses(), posicao.acumulada(), posicao.valorContabil());
    }

    // shortcut: o relatório é montado inteiro na memória, o que serve até algumas dezenas de milhares de itens.
    // Passando disso, troque por um StreamingResponseBody que escreve linha a linha.
    @Transactional(readOnly = true)
    public Relatorio patrimonioCsv(LocalDate em) {
        LocalDate data = em == null ? LocalDate.now(relogio) : em;
        Instant fimDoDia = data.plusDays(1).atStartOfDay(relogio.getZone()).toInstant();

        // Feito para o Excel brasileiro: ";" e vírgula decimal. Sem o BOM, ele lê o UTF-8 como Latin-1 e estraga os acentos.
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("Código;Nome;Categoria;Aquisição;Custo;Vida útil (meses);Meses depreciados;")
                .append("Depreciação acumulada;Valor contábil\r\n");
        for (Ativo ativo : ativos.noPatrimonio(data, fimDoDia)) {
            Categoria categoria = ativo.getCategoria();
            Depreciacao.Posicao posicao = posicao(ativo, data);
            csv.append(String.join(";",
                    campo(ativo.getCodigo()),
                    campo(ativo.getNome()),
                    campo(categoria.getNome()),
                    DATA.format(ativo.getDataAquisicao()),
                    reais(ativo.getValorAquisicao()),
                    String.valueOf(categoria.getVidaUtilMeses()),
                    String.valueOf(posicao.meses()),
                    reais(posicao.acumulada()),
                    reais(posicao.valorContabil()))).append("\r\n");
        }
        return new Relatorio(data, csv.toString());
    }

    private static Depreciacao.Posicao posicao(Ativo ativo, LocalDate data) {
        Categoria categoria = ativo.getCategoria();
        return Depreciacao.calcular(ativo.getValorAquisicao(), categoria.getValorResidualPct(),
                categoria.getVidaUtilMeses(), ativo.getDataAquisicao(), data);
    }

    /**
     * Um campo de texto vindo do usuário. Começando com = + - @, o Excel o executaria como fórmula
     * (injeção de CSV, da lista da OWASP): o ' na frente faz ele virar texto. Com ; aspas ou quebra de linha, vai entre aspas.
     */
    static String campo(String texto) {
        if (texto == null) {
            return "";
        }
        String seguro = !texto.isEmpty() && "=+-@\t\r".indexOf(texto.charAt(0)) >= 0 ? "'" + texto : texto;
        boolean precisaDeAspas = seguro.contains(";") || seguro.contains("\"")
                || seguro.contains("\n") || seguro.contains("\r");
        return precisaDeAspas ? "\"" + seguro.replace("\"", "\"\"") + "\"" : seguro;
    }

    private static String reais(BigDecimal valor) {
        return valor.toPlainString().replace('.', ',');
    }
}
