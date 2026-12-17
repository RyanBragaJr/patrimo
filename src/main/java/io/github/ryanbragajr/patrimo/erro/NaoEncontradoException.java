package io.github.ryanbragajr.patrimo.erro;

/** Vira 404. */
public class NaoEncontradoException extends RuntimeException {

    public NaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
