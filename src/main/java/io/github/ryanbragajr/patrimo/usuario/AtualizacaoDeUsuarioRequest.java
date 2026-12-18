package io.github.ryanbragajr.patrimo.usuario;

import jakarta.validation.constraints.NotNull;

public record AtualizacaoDeUsuarioRequest(@NotNull Papel papel, @NotNull Boolean ativo) {
}
