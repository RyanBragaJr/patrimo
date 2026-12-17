package io.github.ryanbragajr.patrimo.ativo;

import io.github.ryanbragajr.patrimo.categoria.Categoria;
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.Generated;

/** Um bem da empresa: notebook, TV, carro… */
@Entity
public class Ativo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Gerado pelo banco (PAT-000001, sequência ativo_codigo_seq); o Hibernate lê o valor de volta depois do INSERT
    @Generated
    @Column(insertable = false, updatable = false)
    private String codigo;

    private String nome;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Categoria categoria;

    private String marca;

    private String modelo;

    private String numeroSerie;

    private String placa;

    private LocalDate dataAquisicao;

    private BigDecimal valorAquisicao;

    @Enumerated(EnumType.STRING)
    private StatusAtivo status = StatusAtivo.DISPONIVEL;

    private String localizacao;

    // Reservável só sai por reserva, nunca por empréstimo
    private boolean reservavel;

    // Trava otimista: se duas pessoas editarem o mesmo item ao mesmo tempo, a segunda gravação falha em vez de apagar a primeira
    @Version
    private long version;

    @Generated
    @Column(insertable = false, updatable = false)
    private Instant criadoEm;

    private Instant baixadoEm;

    @Enumerated(EnumType.STRING)
    private MotivoBaixa motivoBaixa;

    private String observacaoBaixa;

    /** Toda mudança de status passa por aqui, e a tabela de StatusAtivo decide se pode. */
    public void mudarStatus(StatusAtivo novo, String acao) {
        if (!status.podeIrPara(novo)) {
            throw new ConflitoException("Não dá para " + acao + ": o " + codigo + " está " + status.rotulo() + ".");
        }
        status = novo;
    }

    public void darBaixa(MotivoBaixa motivo, String observacao, Instant em) {
        mudarStatus(StatusAtivo.BAIXADO, "dar baixa");
        motivoBaixa = motivo;
        observacaoBaixa = observacao;
        baixadoEm = em;
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public String getNumeroSerie() {
        return numeroSerie;
    }

    public void setNumeroSerie(String numeroSerie) {
        this.numeroSerie = numeroSerie;
    }

    public String getPlaca() {
        return placa;
    }

    public void setPlaca(String placa) {
        this.placa = placa;
    }

    public LocalDate getDataAquisicao() {
        return dataAquisicao;
    }

    public void setDataAquisicao(LocalDate dataAquisicao) {
        this.dataAquisicao = dataAquisicao;
    }

    public BigDecimal getValorAquisicao() {
        return valorAquisicao;
    }

    public void setValorAquisicao(BigDecimal valorAquisicao) {
        this.valorAquisicao = valorAquisicao;
    }

    public StatusAtivo getStatus() {
        return status;
    }

    public String getLocalizacao() {
        return localizacao;
    }

    public void setLocalizacao(String localizacao) {
        this.localizacao = localizacao;
    }

    public boolean isReservavel() {
        return reservavel;
    }

    public void setReservavel(boolean reservavel) {
        this.reservavel = reservavel;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Instant getBaixadoEm() {
        return baixadoEm;
    }

    public MotivoBaixa getMotivoBaixa() {
        return motivoBaixa;
    }

    public String getObservacaoBaixa() {
        return observacaoBaixa;
    }
}
