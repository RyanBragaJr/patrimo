package io.github.ryanbragajr.patrimo.manutencao;

import io.github.ryanbragajr.patrimo.ativo.AtivoResumo;
import java.math.BigDecimal;
import java.time.Instant;

public record ManutencaoResponse(
        Long id,
        AtivoResumo ativo,
        Instant abertaEm,
        String problema,
        String fornecedor,
        Instant fechadaEm,
        ResultadoManutencao resultado,
        BigDecimal custo) {

    static ManutencaoResponse de(Manutencao manutencao) {
        return new ManutencaoResponse(
                manutencao.getId(),
                AtivoResumo.de(manutencao.getAtivo()),
                manutencao.getAbertaEm(),
                manutencao.getProblema(),
                manutencao.getFornecedor(),
                manutencao.getFechadaEm(),
                manutencao.getResultado(),
                manutencao.getCusto());
    }
}
