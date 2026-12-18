package io.github.ryanbragajr.patrimo.usuario;

import io.github.ryanbragajr.patrimo.pessoa.Pessoa;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;

/** O login de uma pessoa: a mesma chave da pessoa (pessoa_id), o hash da senha e o papel. */
@Entity
public class Usuario {

    @Id
    private Long pessoaId;

    // @MapsId: a chave do usuário é a da pessoa, então uma pessoa tem no máximo um login
    @MapsId
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pessoa_id")
    private Pessoa pessoa;

    private String senhaHash;

    @Enumerated(EnumType.STRING)
    private Papel papel;

    private boolean ativo = true;

    protected Usuario() {
    }

    Usuario(Pessoa pessoa, String senhaHash, Papel papel) {
        this.pessoa = pessoa;
        this.senhaHash = senhaHash;
        this.papel = papel;
    }

    public Long getPessoaId() {
        return pessoaId;
    }

    public Pessoa getPessoa() {
        return pessoa;
    }

    String getSenhaHash() {
        return senhaHash;
    }

    void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }

    public Papel getPapel() {
        return papel;
    }

    void setPapel(Papel papel) {
        this.papel = papel;
    }

    public boolean isAtivo() {
        return ativo;
    }

    void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    boolean gestorAtivo() {
        return ativo && papel == Papel.GESTOR;
    }
}
