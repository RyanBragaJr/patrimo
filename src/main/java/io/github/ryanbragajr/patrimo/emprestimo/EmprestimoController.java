package io.github.ryanbragajr.patrimo.emprestimo;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/emprestimos")
class EmprestimoController {

    private final EmprestimoService servico;

    EmprestimoController(EmprestimoService servico) {
        this.servico = servico;
    }

    @GetMapping
    Page<EmprestimoResponse> listar(@RequestParam(defaultValue = "false") boolean abertos,
            @RequestParam(required = false) Long ativoId, Pageable pagina) {
        return servico.listar(abertos, ativoId, pagina);
    }

    @GetMapping("/atrasados")
    List<EmprestimoResponse> atrasados() {
        return servico.atrasados();
    }

    @GetMapping("/{id}")
    EmprestimoResponse buscar(@PathVariable Long id) {
        return servico.buscar(id);
    }

    @PostMapping
    ResponseEntity<EmprestimoResponse> emprestar(@Valid @RequestBody EmprestimoRequest dados, UriComponentsBuilder uri) {
        EmprestimoResponse criado = servico.emprestar(dados);
        return ResponseEntity.created(uri.path("/api/emprestimos/{id}").build(criado.id())).body(criado);
    }

    @PostMapping("/{id}/devolucao")
    EmprestimoResponse devolver(@PathVariable Long id, @Valid @RequestBody(required = false) DevolucaoRequest dados) {
        return servico.devolver(id, dados == null ? null : dados.observacao());
    }
}
