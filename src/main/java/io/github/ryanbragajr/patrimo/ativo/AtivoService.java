package io.github.ryanbragajr.patrimo.ativo;

import io.github.ryanbragajr.patrimo.Texto;
import io.github.ryanbragajr.patrimo.categoria.Categoria;
import io.github.ryanbragajr.patrimo.categoria.CategoriaRepository;
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AtivoService {

    private final AtivoRepository ativos;
    private final CategoriaRepository categorias;

    public AtivoService(AtivoRepository ativos, CategoriaRepository categorias) {
        this.ativos = ativos;
        this.categorias = categorias;
    }

    public Page<AtivoResponse> listar(Long categoriaId, StatusAtivo status, String busca, Pageable pagina) {
        return ativos.buscar(categoriaId, status, Texto.padraoDeBusca(busca), pagina).map(AtivoResponse::de);
    }

    public AtivoResponse buscar(Long id) {
        return AtivoResponse.de(obter(id));
    }

    public AtivoResponse buscarPorCodigo(String codigo) {
        return ativos.findByCodigo(codigo.toUpperCase(Locale.ROOT))
                .map(AtivoResponse::de)
                .orElseThrow(() -> new NaoEncontradoException("Nenhum item com o código " + codigo + "."));
    }

    @Transactional
    public AtivoResponse criar(AtivoRequest dados) {
        Ativo ativo = new Ativo();
        preencher(ativo, dados);
        return AtivoResponse.de(ativos.save(ativo));
    }

    @Transactional
    public AtivoResponse atualizar(Long id, AtivoRequest dados) {
        Ativo ativo = obter(id);
        preencher(ativo, dados);
        return AtivoResponse.de(ativo);
    }

    // Excluir é para cadastro feito por engano. Item que sai da empresa recebe baixa, que guarda o histórico.
    @Transactional
    public void excluir(Long id) {
        Ativo ativo = obter(id);
        try {
            ativos.delete(ativo);
            ativos.flush(); // grava já, para a chave estrangeira avisar aqui se o item tem histórico
        } catch (DataIntegrityViolationException erro) {
            throw new ConflitoException("O " + ativo.getCodigo()
                    + " tem empréstimos, reservas ou consertos no histórico e não pode ser excluído. Para tirá-lo do patrimônio, dê baixa.");
        }
    }

    private Ativo obter(Long id) {
        return ativos.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Ativo " + id + " não encontrado."));
    }

    private void preencher(Ativo ativo, AtivoRequest dados) {
        Categoria categoria = categorias.findById(dados.categoriaId())
                .orElseThrow(() -> new RegraVioladaException("A categoria " + dados.categoriaId() + " não existe."));
        // A placa é validada antes de mexer no ativo: a consulta de placa repetida faria o Hibernate gravar um ativo pela metade
        String placa = placaValidada(ativo, categoria, dados.placa());

        ativo.setNome(dados.nome().strip());
        ativo.setCategoria(categoria);
        ativo.setMarca(Texto.limpoOuNulo(dados.marca()));
        ativo.setModelo(Texto.limpoOuNulo(dados.modelo()));
        ativo.setNumeroSerie(Texto.limpoOuNulo(dados.numeroSerie()));
        ativo.setPlaca(placa);
        ativo.setDataAquisicao(dados.dataAquisicao());
        // Sempre 2 casas, igual à coluna numeric(14,2): o POST devolveria 98000 e o GET, 98000.00 (o @Digits garante que não há arredondamento)
        ativo.setValorAquisicao(dados.valorAquisicao().setScale(2));
        ativo.setLocalizacao(Texto.limpoOuNulo(dados.localizacao()));
        // shortcut: desmarcar não mexe nas reservas que o item já tem (elas continuam valendo); se confundir, recusar com 409
        ativo.setReservavel(Boolean.TRUE.equals(dados.reservavel()));
    }

    private String placaValidada(Ativo ativo, Categoria categoria, String digitada) {
        String texto = Texto.limpoOuNulo(digitada);
        if (!categoria.exigePlaca()) {
            if (texto != null) {
                throw new RegraVioladaException("A categoria " + categoria.getNome() + " não tem placa.");
            }
            return null;
        }
        if (texto == null) {
            throw new RegraVioladaException("Informe a placa: a categoria " + categoria.getNome() + " exige placa.");
        }
        String placa = Placa.normalizar(texto);
        boolean deOutroAtivo = ativos.findByPlaca(placa)
                .filter(outro -> !outro.getId().equals(ativo.getId()))
                .isPresent();
        if (deOutroAtivo) {
            throw new ConflitoException("Já existe um ativo com a placa " + placa + ".");
        }
        return placa;
    }
}
