package io.github.ryanbragajr.patrimo.depreciacao;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class DepreciacaoController {

    private static final MediaType CSV = MediaType.parseMediaType("text/csv;charset=UTF-8");

    private final DepreciacaoService servico;

    DepreciacaoController(DepreciacaoService servico) {
        this.servico = servico;
    }

    @GetMapping("/api/ativos/{id}/depreciacao")
    DepreciacaoResponse doAtivo(@PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate em) {
        return servico.doAtivo(id, em);
    }

    @GetMapping("/api/relatorios/patrimonio.csv")
    ResponseEntity<String> patrimonio(@RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate em) {
        DepreciacaoService.Relatorio relatorio = servico.patrimonioCsv(em);
        String arquivo = ContentDisposition.attachment().filename("patrimonio-" + relatorio.em() + ".csv").build().toString();
        return ResponseEntity.ok().contentType(CSV).header(HttpHeaders.CONTENT_DISPOSITION, arquivo).body(relatorio.csv());
    }
}
