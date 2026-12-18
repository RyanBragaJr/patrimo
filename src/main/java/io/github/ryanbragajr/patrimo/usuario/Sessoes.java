package io.github.ryanbragajr.patrimo.usuario;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Component;

/**
 * Encerra na hora as sessões abertas de uma pessoa: o próximo pedido delas recebe 401, e a interface leva ao login.
 * Chame depois da transação: quem entrar de novo já precisa ler o papel ou a senha que mudou.
 *
 * shortcut: um login que esteja conferindo a senha exatamente enquanto a pessoa é desativada (uns 100 ms) escapa; para
 * fechar essa janela, conferir a conta de novo a cada pedido.
 */
@Component
class Sessoes {

    private final SessionRegistry registro;

    Sessoes(SessionRegistry registro) {
        this.registro = registro;
    }

    void derrubar(Long pessoaId) {
        derrubarOutras(pessoaId, null);
    }

    /** Todas menos a atual: quem troca a própria senha continua dentro. */
    void derrubarOutras(Long pessoaId, String sessaoAtual) {
        registro.getAllPrincipals().stream()
                .filter(principal -> principal instanceof Conta conta && conta.pessoaId().equals(pessoaId))
                .flatMap(conta -> registro.getAllSessions(conta, false).stream())
                .filter(sessao -> !sessao.getSessionId().equals(sessaoAtual))
                .forEach(SessionInformation::expireNow);
    }
}
