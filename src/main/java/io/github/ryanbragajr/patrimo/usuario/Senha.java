package io.github.ryanbragajr.patrimo.usuario;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/** A regra de senha, conferida na NIST SP 800-63B-4 (seção 3.1.1.2). Sem regra de maiúscula, número ou símbolo: a NIST proíbe. */
final class Senha {

    // Escolha 4 do Ryan: 15 caracteres, o mínimo da NIST quando a senha é o único fator de login, como aqui
    static final int MINIMO = 15;

    // O bcrypt só lê os primeiros 72 bytes: o resto seria ignorado sem aviso. Cada letra com acento conta 2 bytes.
    static final int MAXIMO_EM_BYTES = 72;

    private static final SecureRandom SORTEIO = new SecureRandom();

    private Senha() {
    }

    static boolean cabeNoBcrypt(String senha) {
        return senha.getBytes(StandardCharsets.UTF_8).length <= MAXIMO_EM_BYTES;
    }

    /** 15 bytes sorteados viram 20 letras (Base64 de URL): cerca de 120 bits, bem acima do mínimo. */
    static String temporaria() {
        byte[] bytes = new byte[15];
        SORTEIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
