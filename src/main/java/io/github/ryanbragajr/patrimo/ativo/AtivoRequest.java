package io.github.ryanbragajr.patrimo.ativo;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** O que chega no POST e no PUT. A placa é validada no serviço, porque depende da categoria. */
public record AtivoRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotNull Long categoriaId,
        @Size(max = 60) String marca,
        @Size(max = 60) String modelo,
        @Size(max = 80) String numeroSerie,
        String placa,
        @NotNull @PastOrPresent LocalDate dataAquisicao,
        @NotNull @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal valorAquisicao,
        @Size(max = 120) String localizacao,
        // Opcional: sem o campo, o item não é reservável
        Boolean reservavel) {
}
