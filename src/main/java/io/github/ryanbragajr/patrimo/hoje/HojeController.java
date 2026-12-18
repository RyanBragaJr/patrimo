package io.github.ryanbragajr.patrimo.hoje;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class HojeController {

    private final HojeService servico;

    HojeController(HojeService servico) {
        this.servico = servico;
    }

    @GetMapping("/api/hoje")
    HojeResponse hoje() {
        return servico.hoje();
    }
}
