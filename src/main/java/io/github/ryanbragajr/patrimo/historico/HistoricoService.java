package io.github.ryanbragajr.patrimo.historico;

import io.github.ryanbragajr.patrimo.ativo.Ativo;
import io.github.ryanbragajr.patrimo.ativo.AtivoRepository;
import io.github.ryanbragajr.patrimo.ativo.AtivoResumo;
import io.github.ryanbragajr.patrimo.emprestimo.Emprestimo;
import io.github.ryanbragajr.patrimo.emprestimo.EmprestimoRepository;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import io.github.ryanbragajr.patrimo.historico.HistoricoResponse.Evento;
import io.github.ryanbragajr.patrimo.historico.HistoricoResponse.TipoEvento;
import io.github.ryanbragajr.patrimo.manutencao.Manutencao;
import io.github.ryanbragajr.patrimo.manutencao.ManutencaoRepository;
import io.github.ryanbragajr.patrimo.manutencao.ResultadoManutencao;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A linha do tempo de um item: junta o cadastro, os empréstimos, os consertos e a baixa. Só lê. */
@Service
@Transactional(readOnly = true)
public class HistoricoService {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");

    private final AtivoRepository ativos;
    private final EmprestimoRepository emprestimos;
    private final ManutencaoRepository manutencoes;

    public HistoricoService(AtivoRepository ativos, EmprestimoRepository emprestimos,
            ManutencaoRepository manutencoes) {
        this.ativos = ativos;
        this.emprestimos = emprestimos;
        this.manutencoes = manutencoes;
    }

    public HistoricoResponse doAtivo(Long id) {
        Ativo ativo = ativos.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Ativo " + id + " não encontrado."));
        List<Evento> eventos = new ArrayList<>();
        eventos.add(new Evento(ativo.getCriadoEm(), TipoEvento.CADASTRO, "Cadastrado como " + ativo.getCodigo()));

        for (Emprestimo emprestimo : emprestimos.findByAtivoIdOrderByRetiradoEm(id)) {
            String nome = emprestimo.getPessoa().getNome();
            String prevista = emprestimo.getDevolucaoPrevista() == null ? ""
                    : ", devolução prevista para " + DATA.format(emprestimo.getDevolucaoPrevista());
            eventos.add(new Evento(emprestimo.getRetiradoEm(), TipoEvento.EMPRESTIMO, "Emprestado para " + nome + prevista));
            if (!emprestimo.aberto()) {
                eventos.add(new Evento(emprestimo.getDevolvidoEm(), TipoEvento.FIM_DO_EMPRESTIMO,
                        "Fim do empréstimo de " + nome + complemento(emprestimo.getObservacaoDevolucao())));
            }
        }

        BigDecimal custoTotal = new BigDecimal("0.00");
        for (Manutencao manutencao : manutencoes.findByAtivoIdOrderByAbertaEm(id)) {
            String fornecedor = manutencao.getFornecedor() == null ? "" : " (" + manutencao.getFornecedor() + ")";
            eventos.add(new Evento(manutencao.getAbertaEm(), TipoEvento.CONSERTO_ABERTO,
                    "Foi para o conserto: " + manutencao.getProblema() + fornecedor));
            if (!manutencao.aberta()) {
                String resultado = manutencao.getResultado() == ResultadoManutencao.CONSERTADO
                        ? "Voltou do conserto" : "Não teve conserto";
                String custo = manutencao.getCusto() == null ? ""
                        : ", custo de " + NumberFormat.getCurrencyInstance(BRASIL).format(manutencao.getCusto());
                eventos.add(new Evento(manutencao.getFechadaEm(), TipoEvento.CONSERTO_FECHADO, resultado + custo));
                if (manutencao.getCusto() != null) {
                    custoTotal = custoTotal.add(manutencao.getCusto());
                }
            }
        }

        if (ativo.getBaixadoEm() != null) {
            eventos.add(new Evento(ativo.getBaixadoEm(), TipoEvento.BAIXA,
                    "Baixa por " + ativo.getMotivoBaixa().rotulo() + complemento(ativo.getObservacaoBaixa())));
        }

        // O sort de List é estável: no mesmo instante (o empréstimo que fecha quando o conserto abre),
        // fica a ordem em que os eventos foram somados acima, que já é a certa
        eventos.sort(Comparator.comparing(Evento::quando));
        return new HistoricoResponse(AtivoResumo.de(ativo), ativo.getStatus(), custoTotal, eventos);
    }

    private static String complemento(String observacao) {
        return observacao == null ? "" : ": " + observacao;
    }
}
