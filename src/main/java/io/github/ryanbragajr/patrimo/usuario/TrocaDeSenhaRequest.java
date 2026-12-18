package io.github.ryanbragajr.patrimo.usuario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// O limite de 72 bytes fica no serviço: o @Size conta letras, e uma letra com acento ocupa 2 bytes
public record TrocaDeSenhaRequest(
        @NotBlank String senhaAtual,
        @NotNull @Size(min = Senha.MINIMO, message = "deve ter pelo menos {min} caracteres") String novaSenha) {
}
