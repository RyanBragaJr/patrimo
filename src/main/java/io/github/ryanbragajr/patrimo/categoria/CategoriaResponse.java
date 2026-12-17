package io.github.ryanbragajr.patrimo.categoria;

public record CategoriaResponse(Long id, String nome, boolean exigePlaca) {

    public static CategoriaResponse de(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNome(), categoria.exigePlaca());
    }
}
