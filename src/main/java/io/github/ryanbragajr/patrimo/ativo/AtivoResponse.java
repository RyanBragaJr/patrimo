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
        String localizacao,
        Instant criadoEm) {

    static AtivoResponse de(Ativo ativo) {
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
                ativo.getLocalizacao(),
                ativo.getCriadoEm());
    }
}
