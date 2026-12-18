package io.github.ryanbragajr.patrimo.usuario;

/** Nunca leva a senha nem o hash. */
public record UsuarioResponse(Long pessoaId, String nome, String email, Papel papel, boolean ativo) {

    static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(usuario.getPessoaId(), usuario.getPessoa().getNome(), usuario.getPessoa().getEmail(),
                usuario.getPapel(), usuario.isAtivo());
    }
}
