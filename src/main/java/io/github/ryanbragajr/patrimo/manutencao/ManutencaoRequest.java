package io.github.ryanbragajr.patrimo.manutencao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ManutencaoRequest(
        @NotNull Long ativoId,
        @NotBlank @Size(max = 500) String problema,
        @Size(max = 120) String fornecedor) {
}
