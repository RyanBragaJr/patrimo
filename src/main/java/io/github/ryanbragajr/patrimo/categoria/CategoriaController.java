package io.github.ryanbragajr.patrimo.categoria;

import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categorias")
class CategoriaController {

    private final CategoriaRepository categorias;

    CategoriaController(CategoriaRepository categorias) {
        this.categorias = categorias;
    }

    // Sem regra de negócio além da validação: uma camada de serviço aqui só repassaria a chamada
    @GetMapping
    List<CategoriaResponse> listar() {
        return categorias.findAll(Sort.by("nome")).stream().map(CategoriaResponse::de).toList();
    }

    // shortcut: a depreciação é calculada na hora, então mudar a vida útil refaz as contas do passado de toda a
    // categoria. Um sistema contábil de verdade fecharia os meses (gravaria cada parcela); fica para depois do portfólio.
    @PutMapping("/{id}/depreciacao")
    CategoriaResponse definirDepreciacao(@PathVariable Long id, @Valid @RequestBody DepreciacaoDaCategoriaRequest dados) {
        Categoria categoria = categorias.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Categoria " + id + " não encontrada."));
        categoria.definirDepreciacao(dados.vidaUtilMeses(), dados.valorResidualPct());
        return CategoriaResponse.de(categorias.save(categoria));
    }
}
