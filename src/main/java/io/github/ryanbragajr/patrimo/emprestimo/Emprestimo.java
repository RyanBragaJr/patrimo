package io.github.ryanbragajr.patrimo.emprestimo;

import io.github.ryanbragajr.patrimo.ativo.Ativo;
import io.github.ryanbragajr.patrimo.pessoa.Pessoa;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.Instant;
import java.time.LocalDate;

/** Um item com uma pessoa. Fica aberto até a devolução (ou até ir para o conserto ou receber baixa). */
@Entity
public class Emprestimo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Ativo ativo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Pessoa pessoa;

    private Instant retiradoEm;

    private LocalDate devolucaoPrevista;

    private Instant devolvidoEm;

    private String observacao;

    private String observacaoDevolucao;

    protected Emprestimo() {
    }

    public Emprestimo(Ativo ativo, Pessoa pessoa, Instant retiradoEm, LocalDate devolucaoPrevista, String observacao) {
        this.ativo = ativo;
        this.pessoa = pessoa;
        this.retiradoEm = retiradoEm;
        this.devolucaoPrevista = devolucaoPrevista;
        this.observacao = observacao;
    }

    public void encerrar(Instant em, String observacao) {
        devolvidoEm = em;
        observacaoDevolucao = observacao;
    }

    public boolean aberto() {
        return devolvidoEm == null;
    }

    public boolean atrasado(LocalDate hoje) {
        return aberto() && devolucaoPrevista != null && devolucaoPrevista.isBefore(hoje);
    }

    public Long getId() {
        return id;
    }

    public Ativo getAtivo() {
        return ativo;
    }

    public Pessoa getPessoa() {
        return pessoa;
    }

    public Instant getRetiradoEm() {
        return retiradoEm;
    }

    public LocalDate getDevolucaoPrevista() {
        return devolucaoPrevista;
    }

    public Instant getDevolvidoEm() {
        return devolvidoEm;
    }

    public String getObservacao() {
        return observacao;
    }

    public String getObservacaoDevolucao() {
        return observacaoDevolucao;
    }
}
