package io.github.ryanbragajr.patrimo.reserva;

import io.github.ryanbragajr.patrimo.ativo.Ativo;
import io.github.ryanbragajr.patrimo.pessoa.Pessoa;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import java.time.Duration;
import java.time.Instant;

/** Um horário com um item. Ativa até ser cancelada (antes da retirada) ou concluída (na devolução). */
@Entity
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Ativo ativo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Pessoa pessoa;

    private Instant inicio;

    private Instant fim;

    // Fim + folga: é este o horário que a exclusion constraint do banco compara
    private Instant bloqueadoAte;

    @Enumerated(EnumType.STRING)
    private StatusReserva status = StatusReserva.ATIVA;

    private String observacao;

    private Instant retiradaEm;

    private Instant encerradaEm;

    private String observacaoEncerramento;

    // Cancelar e retirar a mesma reserva ao mesmo tempo: a segunda gravação falha em vez de misturar as duas
    @Version
    private long version;

    protected Reserva() {
    }

    public Reserva(Ativo ativo, Pessoa pessoa, Instant inicio, Instant fim, Duration folga, String observacao) {
        this.ativo = ativo;
        this.pessoa = pessoa;
        this.inicio = inicio;
        this.fim = fim;
        this.bloqueadoAte = fim.plus(folga);
        this.observacao = observacao;
    }

    void retirar(Instant em) {
        retiradaEm = em;
    }

    void concluir(Instant em, String observacao) {
        encerrar(StatusReserva.CONCLUIDA, em, observacao);
    }

    void cancelar(Instant em, String observacao) {
        encerrar(StatusReserva.CANCELADA, em, observacao);
    }

    private void encerrar(StatusReserva novo, Instant em, String observacao) {
        status = novo;
        encerradaEm = em;
        observacaoEncerramento = observacao;
    }

    public boolean retirada() {
        return retiradaEm != null;
    }

    boolean atrasada(Instant agora) {
        return status == StatusReserva.ATIVA && retirada() && fim.isBefore(agora);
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

    public Instant getInicio() {
        return inicio;
    }

    public Instant getFim() {
        return fim;
    }

    public StatusReserva getStatus() {
        return status;
    }

    public String getObservacao() {
        return observacao;
    }

    public Instant getRetiradaEm() {
        return retiradaEm;
    }

    public Instant getEncerradaEm() {
        return encerradaEm;
    }

    public String getObservacaoEncerramento() {
        return observacaoEncerramento;
    }
}
