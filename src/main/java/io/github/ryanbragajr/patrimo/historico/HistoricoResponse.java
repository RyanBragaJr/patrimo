package io.github.ryanbragajr.patrimo.historico;

import io.github.ryanbragajr.patrimo.ativo.AtivoResumo;
import io.github.ryanbragajr.patrimo.ativo.StatusAtivo;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record HistoricoResponse(
        AtivoResumo ativo,
        StatusAtivo status,
        BigDecimal custoTotalConsertos,
        List<Evento> eventos) {

    /** O tipo serve para a tela escolher o ícone; a descrição já vem pronta para ler. */
    public record Evento(Instant quando, TipoEvento tipo, String descricao) {
    }

    public enum TipoEvento {
        CADASTRO, EMPRESTIMO, FIM_DO_EMPRESTIMO, RETIRADA, FIM_DA_RESERVA, CONSERTO_ABERTO, CONSERTO_FECHADO, BAIXA
    }
}
