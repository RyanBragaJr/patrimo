package io.github.ryanbragajr.patrimo.erro;

/** Vira 409: o pedido bate com algo que já existe (ex.: placa repetida). */
public class ConflitoException extends RuntimeException {

    // Opcional: o registro que causou o conflito, devolvido no corpo do erro como "conflito"
    private final transient Object conflito;

    public ConflitoException(String mensagem) {
        this(mensagem, null);
    }

    public ConflitoException(String mensagem, Object conflito) {
        super(mensagem);
        this.conflito = conflito;
    }

    public Object getConflito() {
        return conflito;
    }
}
