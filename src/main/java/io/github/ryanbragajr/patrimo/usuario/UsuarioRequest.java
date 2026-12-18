package io.github.ryanbragajr.patrimo.usuario;

import jakarta.validation.constraints.NotNull;

/** Dá login a uma pessoa que já está cadastrada. A senha é sorteada pelo Patrimo, não escolhida pelo gestor. */
public record UsuarioRequest(@NotNull Long pessoaId, @NotNull Papel papel) {
}
