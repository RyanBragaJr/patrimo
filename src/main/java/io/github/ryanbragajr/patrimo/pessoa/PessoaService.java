package io.github.ryanbragajr.patrimo.pessoa;

import io.github.ryanbragajr.patrimo.Texto;
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PessoaService {

    private final PessoaRepository pessoas;

    public PessoaService(PessoaRepository pessoas) {
        this.pessoas = pessoas;
    }

    public Page<PessoaResponse> listar(String busca, Pageable pagina) {
        // Ordem fixa, por nome: o ?sort= é ignorado (um campo que não existe virava erro 500). O id desempata os nomes
        // iguais: sem ele, a mesma pessoa podia aparecer em duas páginas, e outra em nenhuma
        Pageable porNome = PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), Sort.by("nome", "id"));
        return pessoas.buscar(Texto.padraoDeBusca(busca), porNome).map(PessoaResponse::de);
    }

    public PessoaResponse buscar(Long id) {
        return PessoaResponse.de(obter(id));
    }

    @Transactional
    public PessoaResponse criar(PessoaRequest dados) {
        Pessoa pessoa = new Pessoa();
        preencher(pessoa, dados);
        return PessoaResponse.de(pessoas.save(pessoa));
    }

    @Transactional
    public PessoaResponse atualizar(Long id, PessoaRequest dados) {
        Pessoa pessoa = obter(id);
        preencher(pessoa, dados);
        return PessoaResponse.de(pessoa);
    }

    private Pessoa obter(Long id) {
        return pessoas.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Pessoa " + id + " não encontrada."));
    }

    private void preencher(Pessoa pessoa, PessoaRequest dados) {
        // Minúsculas: Ana@Empresa.com e ana@empresa.com são o mesmo e-mail, e o UNIQUE do banco tem que saber disso
        String email = dados.email().strip().toLowerCase(Locale.ROOT);
        // Conferido antes dos setters, como a placa do ativo: a consulta faria o Hibernate gravar a pessoa pela metade
        boolean deOutraPessoa = pessoas.findByEmail(email)
                .filter(outra -> !outra.getId().equals(pessoa.getId()))
                .isPresent();
        if (deOutraPessoa) {
            throw new ConflitoException("Já existe uma pessoa com o e-mail " + email + ".");
        }
        pessoa.setNome(dados.nome().strip());
        pessoa.setEmail(email);
        pessoa.setSetor(Texto.limpoOuNulo(dados.setor()));
    }
}
