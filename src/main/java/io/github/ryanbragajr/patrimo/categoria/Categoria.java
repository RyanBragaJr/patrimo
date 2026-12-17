package io.github.ryanbragajr.patrimo.categoria;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Tipo de bem (Notebook, Carro…). As 8 iniciais vêm da migração V1. */
@Entity
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;

    private boolean exigePlaca;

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
}
