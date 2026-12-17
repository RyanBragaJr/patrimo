package io.github.ryanbragajr.patrimo.erro;

/** Vira 422: o pedido veio bem formado, mas fere uma regra do negócio (ex.: notebook com placa). */
public class RegraVioladaException extends RuntimeException {

    public RegraVioladaException(String mensagem) {
        super(mensagem);
    }
}
