package io.github.ryanbragajr.patrimo.manutencao;

import io.github.ryanbragajr.patrimo.Texto;
import io.github.ryanbragajr.patrimo.ativo.Ativo;
import io.github.ryanbragajr.patrimo.ativo.AtivoRepository;
import io.github.ryanbragajr.patrimo.ativo.MotivoBaixa;
import io.github.ryanbragajr.patrimo.ativo.StatusAtivo;
import io.github.ryanbragajr.patrimo.emprestimo.EmprestimoRepository;
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import io.github.ryanbragajr.patrimo.reserva.ReservaService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ManutencaoService {

    private final ManutencaoRepository manutencoes;
    private final AtivoRepository ativos;
    private final EmprestimoRepository emprestimos;
    private final ReservaService reservas;
    private final Clock relogio;

    public ManutencaoService(ManutencaoRepository manutencoes, AtivoRepository ativos,
            EmprestimoRepository emprestimos, ReservaService reservas, Clock relogio) {
        this.manutencoes = manutencoes;
        this.ativos = ativos;
        this.emprestimos = emprestimos;
        this.reservas = reservas;
        this.relogio = relogio;
    }

    public Page<ManutencaoResponse> listar(boolean soAbertas, Pageable pagina) {
        // Ordem fixa, dos mais recentes: o ?sort= é ignorado (um campo que não existe virava erro 500)
        Pageable recentes = PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(),
                Sort.by(Sort.Direction.DESC, "abertaEm"));
        Page<Manutencao> encontradas = soAbertas
                ? manutencoes.findByFechadaEmIsNull(recentes)
                : manutencoes.findAll(recentes);
        return encontradas.map(ManutencaoResponse::de);
    }

    public ManutencaoResponse buscar(Long id) {
        return ManutencaoResponse.de(obter(id));
    }

    @Transactional
    public ManutencaoResponse abrir(ManutencaoRequest dados) {
        Ativo ativo = ativos.findById(dados.ativoId())
                .orElseThrow(() -> new RegraVioladaException("O ativo " + dados.ativoId() + " não existe."));
        Instant agora = Instant.now(relogio);
        ativo.mudarStatus(StatusAtivo.EM_MANUTENCAO, "abrir conserto");
        // Escolha 1 do Ryan: quebrou com a pessoa, vai direto para o conserto, e o empréstimo fecha sozinho
        emprestimos.findByAtivoIdAndDevolvidoEmIsNull(ativo.getId())
                .ifPresent(emprestimo -> emprestimo.encerrar(agora, "foi para o conserto"));
        // O mesmo vale para o item reservável retirado; as reservas futuras continuam (ele pode voltar a tempo)
        reservas.encerrarRetirada(ativo, "foi para o conserto", agora);
        Manutencao nova = new Manutencao(ativo, agora, dados.problema().strip(), Texto.limpoOuNulo(dados.fornecedor()));
        return ManutencaoResponse.de(manutencoes.save(nova));
    }

    @Transactional
    public ManutencaoResponse fechar(Long id, FechamentoRequest dados) {
        Manutencao manutencao = obter(id);
        if (!manutencao.aberta()) {
            throw new ConflitoException("O conserto " + id + " já foi fechado.");
        }
        Instant agora = Instant.now(relogio);
        Ativo ativo = manutencao.getAtivo();
        if (dados.resultado() == ResultadoManutencao.CONSERTADO) {
            ativo.mudarStatus(StatusAtivo.DISPONIVEL, "fechar o conserto");
        } else {
            ativo.darBaixa(MotivoBaixa.SEM_CONSERTO, null, agora);
            reservas.cancelarPendentes(ativo, "o item recebeu baixa", agora);
        }
        // 2 casas, igual à coluna numeric(14,2) (o @Digits do pedido garante que não há arredondamento)
        BigDecimal custo = dados.custo() == null ? null : dados.custo().setScale(2);
        manutencao.fechar(agora, dados.resultado(), custo);
        return ManutencaoResponse.de(manutencao);
    }

    private Manutencao obter(Long id) {
        return manutencoes.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Conserto " + id + " não encontrado."));
    }
}
