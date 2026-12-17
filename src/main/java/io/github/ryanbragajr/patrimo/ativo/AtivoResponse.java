package io.github.ryanbragajr.patrimo.ativo;

import io.github.ryanbragajr.patrimo.categoria.CategoriaResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record AtivoResponse(
        Long id,
        String codigo,
        String nome,
        CategoriaResponse categoria,
        String marca,
        String modelo,
        String numeroSerie,
        String placa,
        LocalDate dataAquisicao,
        BigDecimal valorAquisicao,
        StatusAtivo status,
        boolean reservavel,
        String localizacao,
        Instant criadoEm,
        Baixa baixa) {

    /** Vem preenchida só quando o item foi baixado. */
    public record Baixa(Instant em, MotivoBaixa motivo, String observacao) {
    }

    public static AtivoResponse de(Ativo ativo) {
        Baixa baixa = ativo.getBaixadoEm() == null ? null
                : new Baixa(ativo.getBaixadoEm(), ativo.getMotivoBaixa(), ativo.getObservacaoBaixa());
        return new AtivoResponse(
                ativo.getId(),
                ativo.getCodigo(),
                ativo.getNome(),
                CategoriaResponse.de(ativo.getCategoria()),
                ativo.getMarca(),
                ativo.getModelo(),
                ativo.getNumeroSerie(),
                ativo.getPlaca(),
                ativo.getDataAquisicao(),
                ativo.getValorAquisicao(),
                ativo.getStatus(),
                ativo.isReservavel(),
                ativo.getLocalizacao(),
                ativo.getCriadoEm(),
                baixa);
    }
}
