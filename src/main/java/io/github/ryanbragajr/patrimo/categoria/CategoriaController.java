package io.github.ryanbragajr.patrimo.categoria;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categorias")
class CategoriaController {

    private final CategoriaRepository categorias;

    CategoriaController(CategoriaRepository categorias) {
        this.categorias = categorias;
    }

    // Só leitura e sem regra de negócio: uma camada de serviço aqui só repassaria a chamada.
    @GetMapping
    List<CategoriaResponse> listar() {
        return categorias.findAll(Sort.by("nome")).stream().map(CategoriaResponse::de).toList();
    }
}
