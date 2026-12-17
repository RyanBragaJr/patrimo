package io.github.ryanbragajr.patrimo.historico;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class HistoricoController {

    private final HistoricoService servico;

    HistoricoController(HistoricoService servico) {
        this.servico = servico;
    }

    @GetMapping("/api/ativos/{id}/historico")
    HistoricoResponse doAtivo(@PathVariable Long id) {
        return servico.doAtivo(id);
    }
}
