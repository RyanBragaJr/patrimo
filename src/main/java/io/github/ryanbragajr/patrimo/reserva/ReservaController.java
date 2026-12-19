package io.github.ryanbragajr.patrimo.reserva;

import io.github.ryanbragajr.patrimo.ativo.AtivoResponse;
import io.github.ryanbragajr.patrimo.usuario.Conta;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
class ReservaController {

    private final ReservaService servico;

    ReservaController(ReservaService servico) {
        this.servico = servico;
    }

    @GetMapping("/api/reservas")
    Page<ReservaResponse> listar(@RequestParam(defaultValue = "false") boolean ativas,
            @RequestParam(required = false) Long ativoId, Pageable pagina) {
        return servico.listar(ativas, ativoId, pagina);
    }

    @GetMapping("/api/reservas/{id}")
    ReservaResponse buscar(@PathVariable Long id) {
        return servico.buscar(id);
    }

    @PostMapping("/api/reservas")
    ResponseEntity<ReservaResponse> reservar(@Valid @RequestBody ReservaRequest dados, @AuthenticationPrincipal Conta eu,
            UriComponentsBuilder uri) {
        ReservaResponse criada = servico.reservar(dados, eu);
        return ResponseEntity.created(uri.path("/api/reservas/{id}").build(criada.id())).body(criada);
    }

    @PostMapping("/api/reservas/{id}/retirada")
    ReservaResponse retirar(@PathVariable Long id) {
        return servico.retirar(id);
    }

    @PostMapping("/api/reservas/{id}/devolucao")
    ReservaResponse devolver(@PathVariable Long id, @Valid @RequestBody(required = false) EncerramentoRequest dados) {
        return servico.devolver(id, dados == null ? null : dados.observacao());
    }

    @PostMapping("/api/reservas/{id}/cancelamento")
    ReservaResponse cancelar(@PathVariable Long id, @Valid @RequestBody(required = false) EncerramentoRequest dados,
            @AuthenticationPrincipal Conta eu) {
        return servico.cancelar(id, dados == null ? null : dados.observacao(), eu);
    }

    // As duas rotas de /api/ativos ficam aqui porque a resposta depende das reservas, como /historico e /baixa.
    // O Spring escolhe /disponiveis antes de /{id} do AtivoController: o caminho fixo ganha da variável.
    @GetMapping("/api/ativos/disponiveis")
    List<AtivoResponse> disponiveis(
            @RequestParam @DateTimeFormat(iso = ISO.DATE_TIME) OffsetDateTime inicio,
            @RequestParam @DateTimeFormat(iso = ISO.DATE_TIME) OffsetDateTime fim,
            @RequestParam(required = false) Long categoriaId) {
        return servico.disponiveis(categoriaId, inicio, fim);
    }

    @GetMapping("/api/ativos/{id}/agenda")
    List<ReservaResponse> agenda(@PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate de, @AuthenticationPrincipal Conta eu) {
        return servico.agenda(id, de, eu);
    }
}
