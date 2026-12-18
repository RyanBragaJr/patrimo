package io.github.ryanbragajr.patrimo.usuario;

/** A senha temporária aparece só nesta resposta: o banco guarda apenas o hash. Quem recebe troca em Minha conta. */
public record SenhaTemporariaResponse(UsuarioResponse usuario, String senhaTemporaria) {
}
