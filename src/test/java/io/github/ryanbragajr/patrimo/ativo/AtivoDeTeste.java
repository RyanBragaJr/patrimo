package io.github.ryanbragajr.patrimo.ativo;

import io.github.ryanbragajr.patrimo.categoria.Categoria;
import org.springframework.test.util.ReflectionTestUtils;

/** Um Ativo como se tivesse vindo do banco: id, código e status não têm setter, porque quem cuida deles é o sistema. */
public final class AtivoDeTeste {

    private AtivoDeTeste() {
    }

    /** O código segue o id: o item 1 é o PAT-000001. */
    public static Ativo com(long id, StatusAtivo status) {
        Ativo ativo = new Ativo();
        ReflectionTestUtils.setField(ativo, "id", id);
        ReflectionTestUtils.setField(ativo, "codigo", "PAT-%06d".formatted(id));
        ReflectionTestUtils.setField(ativo, "status", status);
        ativo.setNome("Item " + id);
        ativo.setCategoria(new Categoria("Notebook", false));
        return ativo;
    }
}
