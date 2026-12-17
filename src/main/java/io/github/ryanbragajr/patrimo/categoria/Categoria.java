package io.github.ryanbragajr.patrimo.categoria;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;

/** Tipo de bem (Notebook, Carro…). As 8 iniciais vêm da migração V1. */
@Entity
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;

    private boolean exigePlaca;

    // Os mesmos padrões do banco (V4), para valer também numa categoria criada em memória nos testes
    private int vidaUtilMeses = 60;

    private BigDecimal valorResidualPct = BigDecimal.ZERO;

    protected Categoria() {
    }

    public Categoria(String nome, boolean exigePlaca) {
        this.nome = nome;
        this.exigePlaca = exigePlaca;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public boolean exigePlaca() {
        return exigePlaca;
    }

    public int getVidaUtilMeses() {
        return vidaUtilMeses;
    }

    public BigDecimal getValorResidualPct() {
        return valorResidualPct;
    }

    public void definirDepreciacao(int vidaUtilMeses, BigDecimal valorResidualPct) {
        this.vidaUtilMeses = vidaUtilMeses;
        this.valorResidualPct = valorResidualPct;
    }
}
