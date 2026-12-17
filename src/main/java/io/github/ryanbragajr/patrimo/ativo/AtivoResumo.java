package io.github.ryanbragajr.patrimo.ativo;

/** O item em poucas palavras, para ir dentro de um empréstimo, de um conserto ou do histórico. */
public record AtivoResumo(Long id, String codigo, String nome) {

    public static AtivoResumo de(Ativo ativo) {
        return new AtivoResumo(ativo.getId(), ativo.getCodigo(), ativo.getNome());
    }
}
