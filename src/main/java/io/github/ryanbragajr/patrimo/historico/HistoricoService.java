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
import io.github.ryanbragajr.patrimo.reserva.Reserva;
import io.github.ryanbragajr.patrimo.reserva.ReservaRepository;
import io.github.ryanbragajr.patrimo.reserva.StatusReserva;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A linha do tempo de um item: junta o cadastro, os empréstimos, as reservas retiradas, os consertos e a baixa. Só lê. */
@Service
@Transactional(readOnly = true)
public class HistoricoService {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");

    private final AtivoRepository ativos;
    private final EmprestimoRepository emprestimos;
    private final ManutencaoRepository manutencoes;
    private final ReservaRepository reservas;
    // Horário de São Paulo (o fuso do relógio), não o UTC do servidor
    private final DateTimeFormatter dataHora;

    public HistoricoService(AtivoRepository ativos, EmprestimoRepository emprestimos,
            ManutencaoRepository manutencoes, ReservaRepository reservas, Clock relogio) {
        this.ativos = ativos;
        this.emprestimos = emprestimos;
        this.manutencoes = manutencoes;
        this.reservas = reservas;
        this.dataHora = DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm").withZone(relogio.getZone());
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

        // Só a reserva retirada é uso do item; a que foi cancelada ou não foi buscada não entra na linha do tempo.
        // Somada antes dos consertos: a devolução automática ("foi para o conserto") tem o mesmo instante e vem antes.
        for (Reserva reserva : reservas.findByAtivoIdAndRetiradaEmIsNotNullOrderByRetiradaEm(id)) {
            String nome = reserva.getPessoa().getNome();
            eventos.add(new Evento(reserva.getRetiradaEm(), TipoEvento.RETIRADA,
                    "Retirado por " + nome + ", reserva até " + dataHora.format(reserva.getFim())));
            if (reserva.getStatus() == StatusReserva.CONCLUIDA) {
                // Texto neutro, como no empréstimo: a reserva também termina quando o item vai para o conserto ou é roubado
                eventos.add(new Evento(reserva.getEncerradaEm(), TipoEvento.FIM_DA_RESERVA,
                        "Fim da reserva de " + nome + complemento(reserva.getObservacaoEncerramento())));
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
