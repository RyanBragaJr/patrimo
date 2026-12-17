package io.github.ryanbragajr.patrimo.ativo;

import io.github.ryanbragajr.patrimo.categoria.Categoria;
import io.github.ryanbragajr.patrimo.categoria.CategoriaRepository;
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import java.util.Locale;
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
        String texto = textoOuNulo(busca);
        String padrao = texto == null ? null : "%" + texto.toLowerCase(Locale.ROOT) + "%";
        return ativos.buscar(categoriaId, status, padrao, pagina).map(AtivoResponse::de);
    }

    public AtivoResponse buscar(Long id) {
        return AtivoResponse.de(obter(id));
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

    // Excluir é para cadastro feito por engano. Item que sai da empresa recebe "baixa" (fase 2), que guarda o histórico.
    @Transactional
    public void excluir(Long id) {
        ativos.delete(obter(id));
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
        ativo.setMarca(textoOuNulo(dados.marca()));
        ativo.setModelo(textoOuNulo(dados.modelo()));
        ativo.setNumeroSerie(textoOuNulo(dados.numeroSerie()));
        ativo.setPlaca(placa);
        ativo.setDataAquisicao(dados.dataAquisicao());
        // Sempre 2 casas, igual à coluna numeric(14,2): o POST devolveria 98000 e o GET, 98000.00 (o @Digits garante que não há arredondamento)
        ativo.setValorAquisicao(dados.valorAquisicao().setScale(2));
        ativo.setLocalizacao(textoOuNulo(dados.localizacao()));
    }

    private String placaValidada(Ativo ativo, Categoria categoria, String digitada) {
        String texto = textoOuNulo(digitada);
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

    private static String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
