package io.github.ryanbragajr.patrimo.emprestimo;

import io.github.ryanbragajr.patrimo.Texto;
import io.github.ryanbragajr.patrimo.ativo.Ativo;
import io.github.ryanbragajr.patrimo.ativo.AtivoRepository;
import io.github.ryanbragajr.patrimo.ativo.StatusAtivo;
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import io.github.ryanbragajr.patrimo.pessoa.Pessoa;
import io.github.ryanbragajr.patrimo.pessoa.PessoaRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EmprestimoService {

    private final EmprestimoRepository emprestimos;
    private final AtivoRepository ativos;
    private final PessoaRepository pessoas;
    private final Clock relogio;

    public EmprestimoService(EmprestimoRepository emprestimos, AtivoRepository ativos, PessoaRepository pessoas,
            Clock relogio) {
        this.emprestimos = emprestimos;
        this.ativos = ativos;
        this.pessoas = pessoas;
        this.relogio = relogio;
    }

    public Page<EmprestimoResponse> listar(boolean soAbertos, Pageable pagina) {
        // Ordem fixa, dos mais recentes: o ?sort= é ignorado (um campo que não existe virava erro 500)
        Pageable recentes = PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(),
                Sort.by(Sort.Direction.DESC, "retiradoEm"));
        Page<Emprestimo> encontrados = soAbertos
                ? emprestimos.findByDevolvidoEmIsNull(recentes)
                : emprestimos.findAll(recentes);
        LocalDate hoje = LocalDate.now(relogio);
        return encontrados.map(emprestimo -> EmprestimoResponse.de(emprestimo, hoje));
    }

    /** Os empréstimos de uma pessoa, dos mais recentes, para GET /api/eu/emprestimos. */
    public Page<EmprestimoResponse> daPessoa(Long pessoaId, Pageable pagina) {
        Pageable recentes = PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(),
                Sort.by(Sort.Direction.DESC, "retiradoEm"));
        LocalDate hoje = LocalDate.now(relogio);
        return emprestimos.findByPessoaId(pessoaId, recentes).map(emprestimo -> EmprestimoResponse.de(emprestimo, hoje));
    }

    public List<EmprestimoResponse> atrasados() {
        LocalDate hoje = LocalDate.now(relogio);
        return emprestimos.atrasados(hoje).stream().map(emprestimo -> EmprestimoResponse.de(emprestimo, hoje)).toList();
    }

    public EmprestimoResponse buscar(Long id) {
        return EmprestimoResponse.de(obter(id), LocalDate.now(relogio));
    }

    @Transactional
    public EmprestimoResponse emprestar(EmprestimoRequest dados) {
        // Id no corpo que não existe é 422 (pedido errado), como a categoria do ativo; 404 fica para o id da URL
        Ativo ativo = ativos.findById(dados.ativoId())
                .orElseThrow(() -> new RegraVioladaException("O ativo " + dados.ativoId() + " não existe."));
        if (ativo.isReservavel()) {
            throw new RegraVioladaException(
                    "O " + ativo.getCodigo() + " é de uso compartilhado: ele sai por reserva, não por empréstimo.");
        }
        Pessoa pessoa = pessoas.findById(dados.pessoaId())
                .orElseThrow(() -> new RegraVioladaException("A pessoa " + dados.pessoaId() + " não existe."));
        ativo.mudarStatus(StatusAtivo.EM_USO, "emprestar");
        Emprestimo novo = new Emprestimo(ativo, pessoa, Instant.now(relogio), dados.devolucaoPrevista(),
                Texto.limpoOuNulo(dados.observacao()));
        return EmprestimoResponse.de(emprestimos.save(novo), LocalDate.now(relogio));
    }

    @Transactional
    public EmprestimoResponse devolver(Long id, String observacao) {
        Emprestimo emprestimo = obter(id);
        if (!emprestimo.aberto()) {
            throw new ConflitoException("O empréstimo " + id + " já foi encerrado.");
        }
        emprestimo.getAtivo().mudarStatus(StatusAtivo.DISPONIVEL, "devolver");
        emprestimo.encerrar(Instant.now(relogio), Texto.limpoOuNulo(observacao));
        return EmprestimoResponse.de(emprestimo, LocalDate.now(relogio));
    }

    private Emprestimo obter(Long id) {
        return emprestimos.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Empréstimo " + id + " não encontrado."));
    }
}
