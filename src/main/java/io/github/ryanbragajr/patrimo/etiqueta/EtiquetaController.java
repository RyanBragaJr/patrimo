package io.github.ryanbragajr.patrimo.etiqueta;

import io.github.ryanbragajr.patrimo.ativo.AtivoService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class EtiquetaController {

    private static final MediaType SVG = MediaType.parseMediaType("image/svg+xml");

    private final AtivoService ativos;
    private final String endereco;

    EtiquetaController(AtivoService ativos, @Value("${patrimo.etiqueta.endereco}") String endereco) {
        this.ativos = ativos;
        // Sem a barra do fim: "https://patrimo.empresa.com/" daria "//a/PAT-000123" no QR
        this.endereco = endereco.replaceAll("/+$", "");
    }

    // O QR leva o código, não o id: o código é o que está impresso no item e nunca muda (ver a V1)
    @GetMapping("/api/ativos/{id}/etiqueta.svg")
    ResponseEntity<String> etiqueta(@PathVariable Long id) {
        String codigo = ativos.buscar(id).codigo();
        return ResponseEntity.ok().contentType(SVG).body(Etiqueta.svg(endereco + "/a/" + codigo, codigo));
    }
}
