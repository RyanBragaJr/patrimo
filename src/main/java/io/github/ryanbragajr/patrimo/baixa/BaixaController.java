package io.github.ryanbragajr.patrimo.baixa;

import io.github.ryanbragajr.patrimo.ativo.AtivoResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class BaixaController {

    private final BaixaService servico;

    BaixaController(BaixaService servico) {
        this.servico = servico;
    }

    @PostMapping("/api/ativos/{id}/baixa")
    AtivoResponse darBaixa(@PathVariable Long id, @Valid @RequestBody BaixaRequest dados) {
        return servico.darBaixa(id, dados);
    }
}
