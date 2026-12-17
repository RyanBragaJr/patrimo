package io.github.ryanbragajr.patrimo.pessoa;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

// Sem DELETE: quem tem empréstimo no histórico não pode sumir
@RestController
@RequestMapping("/api/pessoas")
class PessoaController {

    private final PessoaService servico;

    PessoaController(PessoaService servico) {
        this.servico = servico;
    }

    @GetMapping
    Page<PessoaResponse> listar(@RequestParam(required = false) String busca, Pageable pagina) {
        return servico.listar(busca, pagina);
    }

    @GetMapping("/{id}")
    PessoaResponse buscar(@PathVariable Long id) {
        return servico.buscar(id);
    }

    @PostMapping
    ResponseEntity<PessoaResponse> criar(@Valid @RequestBody PessoaRequest dados, UriComponentsBuilder uri) {
        PessoaResponse criada = servico.criar(dados);
        return ResponseEntity.created(uri.path("/api/pessoas/{id}").build(criada.id())).body(criada);
    }

    @PutMapping("/{id}")
    PessoaResponse atualizar(@PathVariable Long id, @Valid @RequestBody PessoaRequest dados) {
        return servico.atualizar(id, dados);
    }
}
