package io.github.ryanbragajr.patrimo.usuario;

import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

/**
 * Quem está logado. É o User do Spring (e-mail, hash e papel) com o id da pessoa, que as regras de dono usam:
 * "só cancela as suas reservas". O Spring apaga o hash daqui logo depois do login.
 */
public class Conta extends User {

    private final Long pessoaId;
    private final Papel papel;

    public Conta(Long pessoaId, String email, String senhaHash, Papel papel) {
        super(email, senhaHash, List.of(new SimpleGrantedAuthority("ROLE_" + papel.name())));
        this.pessoaId = pessoaId;
        this.papel = papel;
    }

    static Conta de(Usuario usuario) {
        return new Conta(usuario.getPessoaId(), usuario.getPessoa().getEmail(), usuario.getSenhaHash(), usuario.getPapel());
    }

    public Long pessoaId() {
        return pessoaId;
    }

    public boolean gestor() {
        return papel == Papel.GESTOR;
    }
}
