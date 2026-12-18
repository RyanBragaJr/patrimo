package io.github.ryanbragajr.patrimo.manutencao;

import jakarta.validation.Valid;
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
@RequestMapping("/api/manutencoes")
class ManutencaoController {

    private final ManutencaoService servico;

    ManutencaoController(ManutencaoService servico) {
        this.servico = servico;
    }

    @GetMapping
    Page<ManutencaoResponse> listar(@RequestParam(defaultValue = "false") boolean abertas,
            @RequestParam(required = false) Long ativoId, Pageable pagina) {
        return servico.listar(abertas, ativoId, pagina);
    }

    @GetMapping("/{id}")
    ManutencaoResponse buscar(@PathVariable Long id) {
        return servico.buscar(id);
    }

    @PostMapping
    ResponseEntity<ManutencaoResponse> abrir(@Valid @RequestBody ManutencaoRequest dados, UriComponentsBuilder uri) {
        ManutencaoResponse aberta = servico.abrir(dados);
        return ResponseEntity.created(uri.path("/api/manutencoes/{id}").build(aberta.id())).body(aberta);
    }

    @PostMapping("/{id}/fechamento")
    ManutencaoResponse fechar(@PathVariable Long id, @Valid @RequestBody FechamentoRequest dados) {
        return servico.fechar(id, dados);
    }
}
