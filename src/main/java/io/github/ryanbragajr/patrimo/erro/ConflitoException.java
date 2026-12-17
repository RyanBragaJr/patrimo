package io.github.ryanbragajr.patrimo.erro;

/** Vira 409: o pedido bate com algo que já existe (ex.: placa repetida). */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
