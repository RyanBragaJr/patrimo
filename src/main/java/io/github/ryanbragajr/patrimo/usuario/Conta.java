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

    // O registro de sessões junta as de contas iguais. O User compara pelo e-mail, que muda: quem herdasse o e-mail antigo
    // de alguém com a sessão aberta entraria no grupo dele, e derrubar uma pessoa não acharia as sessões da outra.
    @Override
    public boolean equals(Object outra) {
        return outra instanceof Conta conta && conta.pessoaId.equals(pessoaId);
    }

    @Override
    public int hashCode() {
        return pessoaId.hashCode();
    }
}
