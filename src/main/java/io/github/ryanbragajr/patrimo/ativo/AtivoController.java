package io.github.ryanbragajr.patrimo.ativo;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/ativos")
class AtivoController {

    // Só estes campos podem ir no ?sort=. Sem a lista, um campo que não existe virava erro 500 no Hibernate.
    private static final List<String> ORDENAVEIS =
            List.of("codigo", "nome", "categoria.nome", "status", "dataAquisicao", "valorAquisicao", "criadoEm");

    private final AtivoService servico;

    AtivoController(AtivoService servico) {
        this.servico = servico;
    }

    @GetMapping
    Page<AtivoResponse> listar(
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) StatusAtivo status,
            @RequestParam(required = false) String busca,
            @PageableDefault(sort = "codigo") Pageable pagina) {
        for (Sort.Order ordem : pagina.getSort()) {
            if (!ORDENAVEIS.contains(ordem.getProperty())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não dá para ordenar por '"
                        + ordem.getProperty() + "'. Use: " + String.join(", ", ORDENAVEIS) + ".");
            }
        }
        return servico.listar(categoriaId, status, busca, pagina);
    }

    @GetMapping("/{id}")
    AtivoResponse buscar(@PathVariable Long id) {
        return servico.buscar(id);
    }

    @GetMapping("/codigo/{codigo}")
    AtivoResponse buscarPorCodigo(@PathVariable String codigo) {
        return servico.buscarPorCodigo(codigo);
    }

    @PostMapping
    ResponseEntity<AtivoResponse> criar(@Valid @RequestBody AtivoRequest dados, UriComponentsBuilder uri) {
        AtivoResponse criado = servico.criar(dados);
        return ResponseEntity.created(uri.path("/api/ativos/{id}").build(criado.id())).body(criado);
    }

    @PutMapping("/{id}")
    AtivoResponse atualizar(@PathVariable Long id, @Valid @RequestBody AtivoRequest dados) {
        return servico.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable Long id) {
        servico.excluir(id);
    }
}
