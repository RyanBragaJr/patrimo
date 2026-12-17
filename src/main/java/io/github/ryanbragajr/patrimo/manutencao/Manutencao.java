package io.github.ryanbragajr.patrimo.manutencao;

import io.github.ryanbragajr.patrimo.ativo.Ativo;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.Instant;

/** Um conserto. Aberto até voltar consertado ou sem conserto (aí o item recebe baixa). */
@Entity
public class Manutencao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Ativo ativo;

    private Instant abertaEm;

    private String problema;

    private String fornecedor;

    private Instant fechadaEm;

    @Enumerated(EnumType.STRING)
    private ResultadoManutencao resultado;

    private BigDecimal custo;

    protected Manutencao() {
    }

    public Manutencao(Ativo ativo, Instant abertaEm, String problema, String fornecedor) {
        this.ativo = ativo;
        this.abertaEm = abertaEm;
        this.problema = problema;
        this.fornecedor = fornecedor;
    }

    public void fechar(Instant em, ResultadoManutencao resultado, BigDecimal custo) {
        this.fechadaEm = em;
        this.resultado = resultado;
        this.custo = custo;
    }

    public boolean aberta() {
        return fechadaEm == null;
    }

    public Long getId() {
        return id;
    }

    public Ativo getAtivo() {
        return ativo;
    }

    public Instant getAbertaEm() {
        return abertaEm;
    }

    public String getProblema() {
        return problema;
    }

    public String getFornecedor() {
        return fornecedor;
    }

    public Instant getFechadaEm() {
        return fechadaEm;
    }

    public ResultadoManutencao getResultado() {
        return resultado;
    }

    public BigDecimal getCusto() {
        return custo;
    }
}
