package io.github.ryanbragajr.patrimo.erro;

/** Vira 403: a pessoa está logada e o papel dela até permite a rota, mas o registro é de outra pessoa. */
public class ProibidoException extends RuntimeException {

    public ProibidoException(String mensagem) {
        super(mensagem);
    }
}
