package io.github.ryanbragajr.patrimo.categoria;

import java.math.BigDecimal;

public record CategoriaResponse(
        Long id, String nome, boolean exigePlaca, int vidaUtilMeses, BigDecimal valorResidualPct) {

    public static CategoriaResponse de(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNome(), categoria.exigePlaca(),
                categoria.getVidaUtilMeses(), categoria.getValorResidualPct());
    }
}
